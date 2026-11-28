package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.BlockedClient;
import com.epam.rd.autocode.spring.project.repo.BlockedClientRepository;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.service.BlockedClientService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlockedClientServiceImpl implements BlockedClientService {

    private final BlockedClientRepository blockedClientRepository;
    private final ClientRepository clientRepository;

    @Override
    @Transactional
    public void block(String email) {
        // блокувати можна лише існуючого клієнта
        if (!clientRepository.existsByEmail(email)) {
            throw new NotFoundException("Client not found: " + email);
        }
        // повторно не додаємо, якщо вже заблокований
        if (!blockedClientRepository.existsByEmail(email)) {
            blockedClientRepository.save(new BlockedClient(null, email));
            log.info("Client '{}' blocked", email);
        }
    }

    @Override
    @Transactional
    public void unblock(String email) {
        blockedClientRepository.deleteByEmail(email);
        log.info("Client '{}' unblocked", email);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isBlocked(String email) {
        return blockedClientRepository.existsByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> getBlockedEmails() {
        return blockedClientRepository.findAll().stream()
                .map(BlockedClient::getEmail)
                .collect(Collectors.toSet());
    }
}
