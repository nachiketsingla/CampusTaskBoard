package com.thapar.tasks.dao;

import java.util.Optional;

/**
 * Common contract for every DAO (generic: T is User, Task or Application).
 */
public interface Dao<T> {

    Optional<T> findById(int id);
}
