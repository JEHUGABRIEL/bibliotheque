package com.ibizabroker.bibliotheque.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationScheduler {

    @Autowired
    private ReservationService reservationService;

    @Scheduled(fixedRate = 3600000) // every 1 hour
    public void expirerReservationsPassees() {
        int count = reservationService.expirerReservationsPassees();
        if (count > 0) {
            System.out.println("[Scheduler] " + count + " réservation(s) expirée(s) automatiquement.");
        }
    }
}
