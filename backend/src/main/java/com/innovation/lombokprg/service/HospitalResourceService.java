package com.innovation.lombokprg.service;

import java.util.List;

import com.innovation.lombokprg.model.HospitalResource;

public interface HospitalResourceService {

    HospitalResource insert(HospitalResource resource);

    List<HospitalResource> getAll();

    HospitalResource search(Long id);

    HospitalResource update(HospitalResource resource);

    void delete(Long id);

}