package com.cdran.service;

import com.cdran.repository.CaseEscalationRepository;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farmer;
import com.cdran.model.entity.Outbreak;
import com.cdran.model.entity.TreatmentPrescription;
import com.cdran.model.enums.NotificationType;
import com.cdran.model.enums.TreatmentType;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.OutbreakRepository;
import com.cdran.repository.TreatmentPrescriptionRepository;
import com.cdran.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TreatmentPrescriptionServiceTests {

    @Mock
    private TreatmentPrescriptionRepository prescriptionRepository;

    @Mock
    private DiseaseCaseRepository diseaseCaseRepository;

    @Mock
    private OutbreakRepository outbreakRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private CaseEscalationRepository escalationRepository;

    private TreatmentPrescriptionService service;

    @BeforeEach
    void setUp() {
        service = new TreatmentPrescriptionService(prescriptionRepository, diseaseCaseRepository,
                outbreakRepository, userRepository, notificationService, escalationRepository, 3, 10, 30);
    }

    @Test
    void detectsOutbreakAndNotifiesConfirmedCaseFarmersWhenThresholdIsReached() {
        Expert expert = mock(Expert.class);
        TreatmentPrescription trigger = prescriptionAt(expert, 23.80, 90.40, true);
        TreatmentPrescription nearbyOne = prescriptionAt(expert, 23.81, 90.40, true);
        TreatmentPrescription nearbyTwo = prescriptionAt(expert, 23.80, 90.41, true);
        when(prescriptionRepository.findConfirmedCasesForDiseaseSince(eq("Rice Blast"), any()))
                .thenReturn(List.of(trigger, nearbyOne, nearbyTwo));
        when(outbreakRepository.findByDiseaseNameIgnoreCaseAndStatus(eq("Rice Blast"), any()))
                .thenReturn(List.of());
        when(outbreakRepository.save(any(Outbreak.class))).thenAnswer(invocation -> invocation.getArgument(0));

        int count = service.detectOutbreak(trigger);

        assertEquals(3, count);
        verify(outbreakRepository).save(any(Outbreak.class));
        verify(notificationService, org.mockito.Mockito.times(3)).notify(
                any(Farmer.class), eq(NotificationType.OUTBREAK_ALERT),
                eq("notification.outbreak.detected"), eq("Rice Blast"), eq("/outbreaks"));
    }

    @Test
    void doesNotFlagOrNotifyWhenFewerThanThreeMatchingCasesAreNearby() {
        Expert expert = mock(Expert.class);
        TreatmentPrescription trigger = prescriptionAt(expert, 23.80, 90.40, false);
        TreatmentPrescription nearby = prescriptionAt(expert, 23.81, 90.40, false);
        TreatmentPrescription outsideRadius = prescriptionAt(expert, 24.20, 90.40, false);
        when(prescriptionRepository.findConfirmedCasesForDiseaseSince(eq("Rice Blast"), any()))
                .thenReturn(List.of(trigger, nearby, outsideRadius));

        int count = service.detectOutbreak(trigger);

        assertEquals(2, count);
        verify(outbreakRepository, never()).save(any(Outbreak.class));
        verify(notificationService, never()).notify(
                any(Farmer.class), eq(NotificationType.OUTBREAK_ALERT),
                eq("notification.outbreak.detected"), eq("Rice Blast"), eq("/outbreaks"));
    }

    private TreatmentPrescription prescriptionAt(Expert expert, double latitude, double longitude,
                                                   boolean includeFarmer) {
        DiseaseCase diseaseCase = mock(DiseaseCase.class);
        when(diseaseCase.getLatitude()).thenReturn(latitude);
        when(diseaseCase.getLongitude()).thenReturn(longitude);
        if (includeFarmer) {
            Farmer farmer = mock(Farmer.class);
            when(farmer.getPhone()).thenReturn(latitude + ":" + longitude);
            when(diseaseCase.getFarmer()).thenReturn(farmer);
        }

        TreatmentPrescription prescription = TreatmentPrescription.create();
        prescription.prescribe(diseaseCase, expert, "Rice Blast", TreatmentType.ORGANIC,
                "Example method", "Expert-specified", "Expert-specified", "Follow expert precautions");
        return prescription;
    }
}
