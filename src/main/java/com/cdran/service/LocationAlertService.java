package com.cdran.service;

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

    public int generateAlertsForOutbreaks() {
        int alertsSent = 0;
        List<Outbreak> activeOutbreaks = outbreakRepo.findAll(); 
        List<DiseaseCase> allCases = caseRepo.findAll();

        for (Outbreak outbreak : activeOutbreaks) {
            for (DiseaseCase diseaseCase : allCases) {
                
                // Ensure coordinates are valid (not 0.0, which means no GPS was captured)
                if (diseaseCase.getLatitude() != 0.0 && diseaseCase.getLongitude() != 0.0) {
                    
                    double distance = GeoDistance.km(
                            outbreak.getCenterLatitude(), outbreak.getCenterLongitude(),
                            diseaseCase.getLatitude(), diseaseCase.getLongitude()
                    );

                    // If the reported case is within 50km of the outbreak
                    if (distance <= 50.0) {
                        
                        // Create the notification
                        Notification alert = new Notification(
                                diseaseCase.getFarmer(), // <-- CHANGE THIS if Farmer does not have getUser()
                                NotificationType.OUTBREAK_ALERT,
                                "notification.outbreak.nearby", 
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
}