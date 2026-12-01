package ru.edu.pr09;

// Продажа: неизменяемый record, accessor-ы id(), manager(), region(), amount() генерируются автоматически
public record Sale(String id, String manager, String region, double amount) {}
