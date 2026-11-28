package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Client;
import com.epam.rd.autocode.spring.project.repo.BlockedClientRepository;
import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.OrderRepository;
import com.epam.rd.autocode.spring.project.service.ClientService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Бізнес-логіка клієнтів. Пароль завжди зберігається у вигляді BCrypt-хешу.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClientServiceImpl implements ClientService {

    private final ClientRepository clientRepository;
    private final OrderRepository orderRepository;
    private final BlockedClientRepository blockedClientRepository;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public List<ClientDTO> getAllClients() {
        return clientRepository.findAll().stream()
                .map(client -> modelMapper.map(client, ClientDTO.class))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClientDTO getClientByEmail(String email) {
        return modelMapper.map(findByEmail(email), ClientDTO.class);
    }

    @Override
    @Transactional
    public ClientDTO updateClientByEmail(String email, ClientDTO dto) {
        Client client = findByEmail(email);

        if (dto.getEmail() != null && !dto.getEmail().equals(email)
                && clientRepository.existsByEmail(dto.getEmail())) {
            throw new AlreadyExistException("Client already exists: " + dto.getEmail());
        }

        modelMapper.map(dto, client); // null-поля DTO пропускаються
        // Якщо передано новий пароль - хешуємо його. Якщо null - лишається старий хеш.
        if (dto.getPassword() != null) {
            client.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        log.info("Updating client '{}'", email);
        return modelMapper.map(clientRepository.save(client), ClientDTO.class);
    }

    @Override
    @Transactional
    public void deleteClientByEmail(String email) {
        Client client = findByEmail(email);
        // Спочатку видаляємо замовлення клієнта (зовнішній ключ), разом з ними - їхні позиції
        orderRepository.deleteAll(orderRepository.findByClientEmail(email));
        // Прибираємо запис про блокування, якщо він був
        blockedClientRepository.deleteByEmail(email);
        log.info("Deleting client '{}'", email);
        clientRepository.delete(client);
    }

    @Override
    @Transactional
    public ClientDTO addClient(ClientDTO dto) {
        if (clientRepository.existsByEmail(dto.getEmail())) {
            throw new AlreadyExistException("Client already exists: " + dto.getEmail());
        }
        Client client = modelMapper.map(dto, Client.class);
        client.setPassword(passwordEncoder.encode(dto.getPassword())); // BCrypt
        log.info("Adding client '{}'", dto.getEmail());
        return modelMapper.map(clientRepository.save(client), ClientDTO.class);
    }

    /**
     * Поповнення балансу. Це імітація: реальної оплати немає,
     * сума просто додається до поточного балансу клієнта.
     */
    @Override
    @Transactional
    public ClientDTO topUpBalance(String email, BigDecimal amount) {
        // Захист на рівні сервісу: сума має бути додатною
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        Client client = findByEmail(email);
        BigDecimal current = client.getBalance() == null ? BigDecimal.ZERO : client.getBalance();
        client.setBalance(current.add(amount));
        log.info("Client '{}' topped up balance by {}", email, amount);
        return modelMapper.map(clientRepository.save(client), ClientDTO.class);
    }

    private Client findByEmail(String email) {
        return clientRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Client not found: " + email));
    }
}
