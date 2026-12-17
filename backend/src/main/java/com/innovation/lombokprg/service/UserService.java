package com.innovation.lombokprg.service;

import java.util.List;

import com.innovation.lombokprg.dto.UserDto;
import com.innovation.lombokprg.model.User;

public interface UserService {

    User insert(UserDto ud);

    List<User> getAll();

    User search(Long id);

    void delete(Long id);

    User update(User user);

    User searchByUsername(String uname);

    // NEW
    User updateProfile(Long id, User user);

    User registerCitizenByAsha(UserDto dto, User asha);

}