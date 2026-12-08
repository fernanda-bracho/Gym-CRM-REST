package com.gymcrm.service.impl;

import com.gymcrm.dao.TrainingTypeDao;
import com.gymcrm.model.TrainingType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypeServiceImplTest {

    @Mock
    private TrainingTypeDao trainingTypeDao;
    @InjectMocks
    private TrainingTypeServiceImpl service;

    @Test
    void findAll_returnsTheTypesFromTheDao() {
        List<TrainingType> types = List.of(new TrainingType(1L, "Yoga"), new TrainingType(2L, "Zumba"));
        when(trainingTypeDao.findAll()).thenReturn(types);

        assertEquals(types, service.findAll());
    }
}