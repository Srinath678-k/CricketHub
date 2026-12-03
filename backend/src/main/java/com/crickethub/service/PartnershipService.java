package com.crickethub.service;

import com.crickethub.dto.PartnershipDto;
import com.crickethub.entity.BallDelivery;
import com.crickethub.repository.BallDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PartnershipService {

    private final BallDeliveryRepository deliveryRepository;

    public PartnershipService(BallDeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    public List<PartnershipDto> computePartnerships(Long inningsId) {
        List<BallDelivery> deliveries = deliveryRepository.findByInningsIdOrderBySequenceNumberAsc(inningsId);
        if (deliveries.isEmpty()) return List.of();

        List<PartnershipDto> partnerships = new ArrayList<>();
        int wicketNumber = 1;
        int runs = 0;
        int balls = 0;
        int extras = 0;
        String batter1 = null;
        String batter2 = null;

        for (BallDelivery d : deliveries) {
            if (batter1 == null && d.getStriker() != null) {
                batter1 = d.getStriker().getFullName();
            }
            if (batter2 == null && d.getNonStriker() != null) {
                batter2 = d.getNonStriker().getFullName();
            }

            runs += d.getRunsScored() + d.getExtraRuns();
            extras += d.getExtraRuns();
            if (d.isLegalDelivery()) balls++;

            if (d.isWicket()) {
                partnerships.add(new PartnershipDto(
                    wicketNumber,
                    batter1 != null ? batter1 : "Batter 1",
                    batter2 != null ? batter2 : "Batter 2",
                    runs,
                    balls,
                    extras
                ));
                wicketNumber++;
                runs = 0;
                balls = 0;
                extras = 0;
                batter1 = null;
                batter2 = null;
            }
        }

        // Unbroken current/final partnership
        if (balls > 0 || runs > 0) {
            partnerships.add(new PartnershipDto(
                wicketNumber,
                batter1 != null ? batter1 : "Batter 1",
                batter2 != null ? batter2 : "Batter 2",
                runs,
                balls,
                extras
            ));
        }

        return partnerships;
    }
}
