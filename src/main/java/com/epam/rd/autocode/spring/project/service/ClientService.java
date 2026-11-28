package com.epam.rd.autocode.spring.project.service;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;

import java.math.BigDecimal;
import java.util.List;

/**
 * Інтерфейс сервісу клієнтів (сигнатури з заготовки завдання).
 * Реалізація - ClientServiceImpl.
 */
public interface ClientService {

    List<ClientDTO> getAllClients();

    ClientDTO getClientByEmail(String email);

    ClientDTO updateClientByEmail(String email, ClientDTO client);

    void deleteClientByEmail(String email);

    ClientDTO addClient(ClientDTO client);

    // Поповнити баланс клієнта на вказану суму (сума має бути більшою за нуль)
    ClientDTO topUpBalance(String email, BigDecimal amount);
}
