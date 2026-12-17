package com.innovation.lombokprg.service;

import java.util.List;

import com.innovation.lombokprg.model.Hospital;

public interface HospitalService {

    Hospital insert(Hospital hospital);

    List<Hospital> getAll();

    Hospital search(Long id);

    void delete(Long id);

    Hospital update(Hospital hospital);

}