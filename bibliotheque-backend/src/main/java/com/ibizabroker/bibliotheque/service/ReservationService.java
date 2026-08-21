package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private BooksRepository booksRepository;

    @Autowired
    private UsersRepository usersRepository;

    // Statuses considered "active" per spec: EN_ATTENTE and DISPONIBLE
    private static final List<StatutReservation> STATUTS_ACTIFS = Arrays.asList(
            StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE
    );

    // Statuses that are terminal (cannot change state) per RG-06
    private static final List<StatutReservation> STATUTS_TERMINAUX = Arrays.asList(
            StatutReservation.ANNULEE, StatutReservation.EXPIREE, StatutReservation.HONOREE
    );

    // --- CREATE ---
    public ReservationResponse creer(ReservationRequest request) {
        // Validate inputs
        if (request.getLivreId() == null && request.getAdherentId() == null) {
            throw new IllegalArgumentException("Champs manquants : livreId et adherentId");
        }
        if (request.getLivreId() == null) {
            throw new IllegalArgumentException("Champ manquant : livreId");
        }
        if (request.getAdherentId() == null) {
            throw new IllegalArgumentException("Champ manquant : adherentId");
        }

        // Find book and user (404 if not found)
        Books livre = booksRepository.findById(request.getLivreId())
                .orElseThrow(() -> new NotFoundException("Livre avec l'id " + request.getLivreId() + " non trouvé."));

        Users adherent = usersRepository.findById(request.getAdherentId())
                .orElseThrow(() -> new NotFoundException("Adhérent avec l'id " + request.getAdherentId() + " non trouvé."));

        // RG-01: On ne peut réserver qu'un livre indisponible (noOfCopies == 0)
        if (livre.getNoOfCopies() > 0) {
            throw new ConflictException("RG-01 : On ne peut réserver qu'un livre indisponible. Le livre \"" + livre.getBookName() + "\" est disponible (" + livre.getNoOfCopies() + " exemplaires).");
        }

        // RG-02: Un adhérent ne peut avoir qu'une seule réservation active sur un même livre
        List<Reservation> reservationsExistantes = reservationRepository
                .findByAdherentUserIdAndLivreBookIdAndStatutIn(request.getAdherentId(), request.getLivreId(), STATUTS_ACTIFS);
        if (!reservationsExistantes.isEmpty()) {
            throw new ConflictException("RG-02 : Un adhérent ne peut avoir qu'une seule réservation active sur un même livre.");
        }

        // RG-03: Un adhérent ne peut pas dépasser 3 réservations actives simultanées
        long nombreActives = reservationRepository.countByAdherentUserIdAndStatutIn(request.getAdherentId(), STATUTS_ACTIFS);
        if (nombreActives >= 3) {
            throw new ConflictException("RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives simultanées.");
        }

        // Create reservation
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setDateReservation(new Date());
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        // RG-04: dateExpiration = dateReservation + 7 jours (côté serveur)
        Calendar cal = Calendar.getInstance();
        cal.setTime(reservation.getDateReservation());
        cal.add(Calendar.DATE, 7);
        reservation.setDateExpiration(cal.getTime());

        reservation = reservationRepository.save(reservation);
        return toResponse(reservation);
    }

    // --- LIST ---
    public List<ReservationResponse> lister(String statut, Integer adherentId) {
        if (statut != null && adherentId != null) {
            StatutReservation s = parseStatut(statut);
            return reservationRepository.findByAdherentUserIdAndStatut(adherentId, s)
                    .stream().map(this::toResponse).toList();
        }
        if (statut != null) {
            StatutReservation s = parseStatut(statut);
            return reservationRepository.findByStatut(s)
                    .stream().map(this::toResponse).toList();
        }
        if (adherentId != null) {
            return reservationRepository.findByAdherentUserId(adherentId)
                    .stream().map(this::toResponse).toList();
        }
        return reservationRepository.findAll()
                .stream().map(this::toResponse).toList();
    }

    // --- GET BY ID ---
    public ReservationResponse consulter(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " non trouvée."));
        return toResponse(reservation);
    }

    // --- CANCEL ---
    public ReservationResponse annuler(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " non trouvée."));

        // RG-06: Une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état
        if (STATUTS_TERMINAUX.contains(reservation.getStatut())) {
            throw new ConflictException("RG-06 : Une réservation " + reservation.getStatut() + " ne peut plus changer d'état.");
        }

        // RG-05: Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE
        if (!STATUTS_ACTIFS.contains(reservation.getStatut())) {
            throw new ConflictException("RG-05 : Une réservation ne peut être annulée que si son statut est EN_ATTENTE ou DISPONIBLE.");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        reservation = reservationRepository.save(reservation);
        return toResponse(reservation);
    }

    // --- DELETE ---
    public void supprimer(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation avec l'id " + id + " non trouvée."));
        reservationRepository.delete(reservation);
    }

    // --- EXPIRE OVERDUE (Scheduled) ---
    public int expirerReservationsPassees() {
        List<Reservation> expirees = reservationRepository
                .findByStatutInAndDateExpirationBefore(STATUTS_ACTIFS, new Date());
        for (Reservation r : expirees) {
            r.setStatut(StatutReservation.EXPIREE);
            reservationRepository.save(r);
        }
        return expirees.size();
    }

    // --- LIST EXPIRED ---
    public List<ReservationResponse> listerExpirees() {
        return reservationRepository.findByStatut(StatutReservation.EXPIREE)
                .stream().map(this::toResponse).toList();
    }

    // --- HELPERS ---
    private ReservationResponse toResponse(Reservation reservation) {
        ReservationResponse response = new ReservationResponse();
        response.setId(reservation.getId());
        response.setLivreId(reservation.getLivre().getBookId());
        response.setLivreNom(reservation.getLivre().getBookName());
        response.setAdherentId(reservation.getAdherent().getUserId());
        response.setAdherentNom(reservation.getAdherent().getName());
        response.setDateReservation(reservation.getDateReservation());
        response.setDateExpiration(reservation.getDateExpiration());
        response.setStatut(reservation.getStatut());
        return response;
    }

    private StatutReservation parseStatut(String statut) {
        try {
            return StatutReservation.valueOf(statut.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Statut inconnu : " + statut + ". Valeurs acceptées : EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE");
        }
    }
}
