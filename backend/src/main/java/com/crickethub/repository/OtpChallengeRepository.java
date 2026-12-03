package com.crickethub.repository;

import com.crickethub.entity.OtpChallenge;
import com.crickethub.entity.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OtpChallengeRepository extends JpaRepository<OtpChallenge, Long> {

    Optional<OtpChallenge> findTopByPhoneAndPurposeAndConsumedFalseOrderByCreatedAtDesc(
        String phone,
        OtpPurpose purpose
    );

    Optional<OtpChallenge> findTopByPhoneAndPurposeOrderByCreatedAtDesc(
        String phone,
        OtpPurpose purpose
    );

    List<OtpChallenge> findAllByPhoneAndPurposeAndConsumedFalse(
        String phone,
        OtpPurpose purpose
    );
}
