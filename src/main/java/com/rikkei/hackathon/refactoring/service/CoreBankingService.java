package com.rikkei.hackathon.refactoring.service;

import com.rikkei.hackathon.refactoring.model.Transaction;

public interface CoreBankingService {

    void synchronize(Transaction transaction);
}