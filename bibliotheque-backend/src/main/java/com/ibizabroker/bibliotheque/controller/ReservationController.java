package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.ReservationRequest;
import com.ibizabroker.bibliotheque.entity.ReservationResponse;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Réservations", description = "Gestion des réservations de livres")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    // --- CREATE ---
    @PostMapping
    @Operation(summary = "Créer une réservation", description = "Réserve un livre pour un adhérent. Le livre doit être indisponible (0 exemplaires).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Réservation créée avec succès"),
            @ApiResponse(responseCode = "400", description = "Champs livreId ou adherentId manquants"),
            @ApiResponse(responseCode = "404", description = "Livre ou adhérent non trouvé"),
            @ApiResponse(responseCode = "409", description = "Règle de gestion violée (RG-01, RG-02 ou RG-03)")
    })
    public ResponseEntity<ReservationResponse> creer(@RequestBody ReservationRequest request) {
        ReservationResponse response = reservationService.creer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // --- LIST ---
    @GetMapping
    @Operation(summary = "Lister les réservations", description = "Liste toutes les réservations, filtrable par statut et/ou par adhérent.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste retournée avec succès")
    })
    public ResponseEntity<List<ReservationResponse>> lister(
            @Parameter(description = "Filtrer par statut (EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE)")
            @RequestParam(required = false) String statut,
            @Parameter(description = "Filtrer par ID de l'adhérent")
            @RequestParam(required = false) Integer adherentId) {
        List<ReservationResponse> reservations = reservationService.lister(statut, adherentId);
        return ResponseEntity.ok(reservations);
    }

    // --- GET BY ID ---
    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation", description = "Retourne les détails d'une réservation par son ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation trouvée"),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée")
    })
    public ResponseEntity<ReservationResponse> consulter(@PathVariable Integer id) {
        ReservationResponse response = reservationService.consulter(id);
        return ResponseEntity.ok(response);
    }

    // --- CANCEL ---
    @PatchMapping("/{id}/annuler")
    @Operation(summary = "Annuler une réservation", description = "Annule une réservation. Seules les réservations EN_ATTENTE ou DISPONIBLE peuvent être annulées.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Réservation annulée avec succès"),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée"),
            @ApiResponse(responseCode = "409", description = "Règle de gestion violée (RG-05 ou RG-06)")
    })
    public ResponseEntity<ReservationResponse> annuler(@PathVariable Integer id) {
        ReservationResponse response = reservationService.annuler(id);
        return ResponseEntity.ok(response);
    }

    // --- LIST EXPIRED ---
    @GetMapping("/expirees")
    @Operation(summary = "Lister les réservations expirées", description = "Retourne toutes les réservations dont le statut est EXPIREE.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste retournée avec succès")
    })
    public ResponseEntity<List<ReservationResponse>> listerExpirees() {
        List<ReservationResponse> reservations = reservationService.listerExpirees();
        return ResponseEntity.ok(reservations);
    }

    // --- MANUAL EXPIRE (for testing) ---
    @PostMapping("/expirer")
    @Operation(summary = "Forcer l'expiration des réservations dépassées", description = "Déclenche manuellement le traitement des réservations expirées.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Nombre de réservations expirées")
    })
    public ResponseEntity<String> forcerExpiration() {
        int count = reservationService.expirerReservationsPassees();
        return ResponseEntity.ok(count + " réservation(s) expirée(s).");
    }

    // --- DELETE ---
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une réservation", description = "Supprime définitivement une réservation.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Réservation supprimée avec succès"),
            @ApiResponse(responseCode = "404", description = "Réservation non trouvée")
    })
    public ResponseEntity<Void> supprimer(@PathVariable Integer id) {
        reservationService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
