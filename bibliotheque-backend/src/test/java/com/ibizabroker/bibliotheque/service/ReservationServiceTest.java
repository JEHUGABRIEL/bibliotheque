package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private BooksRepository booksRepository;

    @Mock
    private UsersRepository usersRepository;

    @InjectMocks
    private ReservationService reservationService;

    private Books unavailableBook;
    private Users adherent;

    @BeforeEach
    void setUp() {
        unavailableBook = new Books();
        unavailableBook.setBookId(1);
        unavailableBook.setBookName("Batoula");
        unavailableBook.setNoOfCopies(0);

        adherent = new Users();
        adherent.setUserId(2);
        adherent.setName("User Test");
    }

    // ==================== RG-03 TESTS ====================

    @Test
    void creerReservation_quand3Actives_dejaPresent_doitEchouer() {
        // Arrange: adherent already has 3 active reservations
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(2);

        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(2)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(
                eq(2), eq(1), anyList())).thenReturn(List.of());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(2, List.of(
                StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE)))
                .thenReturn(3L); // already 3 active

        // Act & Assert: should throw ConflictException with RG-03
        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.creer(request));

        assertTrue(ex.getMessage().contains("RG-03"));
        assertTrue(ex.getMessage().contains("3 réservations actives"));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void creerReservation_quandMoinsDe3_doitReussir() {
        // Arrange: adherent has 2 active reservations
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(2);

        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(2)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(
                eq(2), eq(1), anyList())).thenReturn(List.of());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(2, List.of(
                StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE)))
                .thenReturn(2L); // only 2 active → 3rd allowed

        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(10);
            return r;
        });

        // Act
        ReservationResponse response = reservationService.creer(request);

        // Assert
        assertNotNull(response);
        assertEquals(StatutReservation.EN_ATTENTE, response.getStatut());
        verify(reservationRepository, times(1)).save(any(Reservation.class));
    }

    @Test
    void creerReservation_quandExactement3_doitEchouer() {
        // Arrange: adherent has exactly 3 active → 4th should fail
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);
        request.setAdherentId(2);

        when(booksRepository.findById(1)).thenReturn(Optional.of(unavailableBook));
        when(usersRepository.findById(2)).thenReturn(Optional.of(adherent));
        when(reservationRepository.findByAdherentUserIdAndLivreBookIdAndStatutIn(
                eq(2), eq(1), anyList())).thenReturn(List.of());
        when(reservationRepository.countByAdherentUserIdAndStatutIn(2, List.of(
                StatutReservation.EN_ATTENTE, StatutReservation.DISPONIBLE)))
                .thenReturn(3L);

        // Act & Assert
        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.creer(request));
        assertTrue(ex.getMessage().contains("RG-03"));
    }

    // ==================== RG-01 TESTS ====================

    @Test
    void creerReservation_livreDisponible_doitEchouer() {
        Books availableBook = new Books();
        availableBook.setBookId(2);
        availableBook.setBookName("Le Petit Prince");
        availableBook.setNoOfCopies(5);

        ReservationRequest request = new ReservationRequest();
        request.setLivreId(2);
        request.setAdherentId(2);

        when(booksRepository.findById(2)).thenReturn(Optional.of(availableBook));
        when(usersRepository.findById(2)).thenReturn(Optional.of(adherent));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.creer(request));
        assertTrue(ex.getMessage().contains("RG-01"));
    }

    // ==================== RG-05 TESTS ====================

    @Test
    void annuler_reservationANNULEE_doitEchouer() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setLivre(unavailableBook);
        reservation.setAdherent(adherent);
        reservation.setStatut(StatutReservation.ANNULEE);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> reservationService.annuler(1));
        assertTrue(ex.getMessage().contains("RG-06"));
    }

    @Test
    void annuler_reservationEN_ATTENTE_doitReussir() {
        Reservation reservation = new Reservation();
        reservation.setId(1);
        reservation.setLivre(unavailableBook);
        reservation.setAdherent(adherent);
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        when(reservationRepository.findById(1)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReservationResponse response = reservationService.annuler(1);
        assertEquals(StatutReservation.ANNULEE, response.getStatut());
    }

    // ==================== VALIDATION TESTS ====================

    @Test
    void creerReservation_livreIdManquant_doitEchouer() {
        ReservationRequest request = new ReservationRequest();
        request.setAdherentId(2);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> reservationService.creer(request));
        assertTrue(ex.getMessage().contains("livreId"));
    }

    @Test
    void creerReservation_adherentIdManquant_doitEchouer() {
        ReservationRequest request = new ReservationRequest();
        request.setLivreId(1);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> reservationService.creer(request));
        assertTrue(ex.getMessage().contains("adherentId"));
    }
}
