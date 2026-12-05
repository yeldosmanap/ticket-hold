/**
 * JPA-сущности (Event, Seat, Reservation, OutboxEvent) и их перечисления статусов.
 * Пользователи и роли хранятся в Keycloak, в БД только их id (claim "sub").
 * Схема создаётся Flyway (db/migration), Hibernate её только валидирует.
 */
package com.tickethold.model.entity;
