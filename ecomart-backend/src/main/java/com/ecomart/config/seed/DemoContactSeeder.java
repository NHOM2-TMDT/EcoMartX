package com.ecomart.config.seed;

import com.ecomart.config.seed.DemoSeedSupport.DemoContact;
import com.ecomart.entity.ContactMessage;
import com.ecomart.entity.enums.ContactStatus;
import com.ecomart.repository.ContactMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Seeder domain NỘI DUNG LIÊN HỆ: hộp thư CSKH với cả tin mới và tin đã xử lý, có mốc thời gian thật.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DemoContactSeeder {

    private final ContactMessageRepository contactMessageRepository;
    private final DemoSeedSupport support;
    private final DemoSeedContext context;

    public void seed() {
        if (context.isSkipped()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        for (DemoContact contact : support.contactMessages()) {
            LocalDateTime createdAt = now.minusDays(contact.daysAgo()).minusHours(2);
            ContactMessage saved = contactMessageRepository.saveAndFlush(ContactMessage.builder()
                    .fullName(contact.fullName())
                    .email(contact.email())
                    .phone(contact.phone())
                    .subject(contact.subject())
                    .content(contact.content())
                    .status(contact.resolved() ? ContactStatus.RESOLVED : ContactStatus.NEW)
                    .resolvedAt(contact.resolved() ? createdAt.plusHours(6) : null)
                    .build());
            support.backdate("contact_messages", "created_at", saved.getId(), createdAt);
        }

        log.info("[Demo Seed][Contact] {} tin nhắn liên hệ ({} tin mới chưa xử lý).",
                contactMessageRepository.count(), contactMessageRepository.countByStatus(ContactStatus.NEW));
    }
}
