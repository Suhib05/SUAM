package com.suam.dao;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductDaoTest {

    @Test
    void escapesLikeWildcards() {
        assertEquals("50\\%\\_off\\\\", ProductDao.escapeLike("50%_off\\"));
    }
}
