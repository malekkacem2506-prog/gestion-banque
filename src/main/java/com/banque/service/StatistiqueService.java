package com.banque.service;

import com.banque.dao.AgenceDao;
import com.banque.dao.AgenceDaoJdbc;
import com.banque.dao.ClientDao;
import com.banque.dao.ClientDaoJdbc;
import com.banque.dao.CompteDao;
import com.banque.dao.CompteDaoJdbc;
import com.banque.dao.OperationDao;
import com.banque.dao.OperationDaoJdbc;
import com.banque.modele.Statistiques;

import java.sql.SQLException;

/** Calcule les chiffres clés de la banque (onglet « Statistiques » de l'administrateur). */
public class StatistiqueService {

    private final ClientDao clientDao = new ClientDaoJdbc();
    private final AgenceDao agenceDao = new AgenceDaoJdbc();
    private final CompteDao compteDao = new CompteDaoJdbc();
    private final OperationDao operationDao = new OperationDaoJdbc();

    public Statistiques calculer() {
        try {
            Statistiques stats = new Statistiques();
            stats.setNombreClients(clientDao.compter());
            stats.setNombreAgences(agenceDao.compter());
            stats.setComptesParStatut(compteDao.compterParStatut());
            stats.setEncoursParType(compteDao.sommeSoldesParType());
            stats.setNombreOperationsParType(operationDao.compterParType());
            stats.setMontantOperationsParType(operationDao.sommeParType());
            return stats;
        } catch (SQLException e) {
            throw new ErreurTechniqueException(e);
        }
    }
}
