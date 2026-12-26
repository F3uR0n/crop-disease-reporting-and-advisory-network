package com.cdran.service;

import com.cdran.model.entity.Farmer;
import com.cdran.model.enums.OutbreakStatus;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Notification;
import com.cdran.model.entity.Outbreak;
import com.cdran.model.enums.NotificationType;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.NotificationRepository;
import com.cdran.repository.OutbreakRepository;

@Service
public class LocationAlertService {

    private static final double ALERT_RADIUS_KM = 50;
    private static final String MESSAGE_KEY = "notification.outbreak.nearby";

    private final OutbreakRepository outbreakRepo;
    private final DiseaseCaseRepository caseRepo;
    private final NotificationRepository notificationRepo;

    public LocationAlertService(OutbreakRepository outbreakRepo, 
                                DiseaseCaseRepository caseRepo, 
                                NotificationRepository notificationRepo) {
        this.outbreakRepo = outbreakRepo;
        this.caseRepo = caseRepo;
        this.notificationRepo = notificationRepo;
    }

    /**
     * Warns every farmer who reported a case within ALERT_RADIUS_KM of an active outbreak. A farmer gets
     * one alert per outbreak, however many cases they have and however often this is run.
     */
    @Transactional
    public int generateAlertsForOutbreaks() {
        int alertsSent = 0;
        List<Outbreak> activeOutbreaks = outbreakRepo.findByStatusOrderByCreatedAtDesc(OutbreakStatus.ACTIVE);
        List<DiseaseCase> allCases = caseRepo.findAll();

        for (Outbreak outbreak : activeOutbreaks) {
            for (DiseaseCase diseaseCase : allCases) {
                
                // Ensure coordinates are valid (not 0.0, which means no GPS was captured)
                if (diseaseCase.getLatitude() != 0.0 && diseaseCase.getLongitude() != 0.0) {
                    
                    double distance = GeoDistance.km(
                            outbreak.getCenterLatitude(), outbreak.getCenterLongitude(),
                            diseaseCase.getLatitude(), diseaseCase.getLongitude()
                    );

                    if (distance <= ALERT_RADIUS_KM && !alreadyWarned(diseaseCase.getFarmer(), outbreak)) {
                        Notification alert = new Notification(
                                diseaseCase.getFarmer(),
                                NotificationType.OUTBREAK_ALERT,
                                MESSAGE_KEY,
                                outbreak.getDiseaseName(),
                                "/outbreak-map"
                        );
                        
                        notificationRepo.save(alert);
                        alertsSent++;
                    }
                }
            }
        }
        return alertsSent;
    }

    private boolean alreadyWarned(Farmer farmer, Outbreak outbreak) {
        return notificationRepo.existsByUserAndMessageKeyAndMessageArgAndCreatedAtGreaterThanEqual(
                farmer, MESSAGE_KEY, outbreak.getDiseaseName(), outbreak.getCreatedAt());
    }
}