package com.innovation.lombokprg.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.dto.UserDto;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.UserRepository;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private PasswordEncoder encoder;

    @Override
    public User insert(UserDto ud) {

        String cleanUsername = ud.getUsername().trim();

        Optional<User> opt =
                userRepo.findByUsername(cleanUsername);

        if (opt.isPresent()) {
            throw new RuntimeException("Username already exists");
        }

        User u = new User();

        u.setUsername(cleanUsername);

        u.setPassword(
            encoder.encode(ud.getPassword())
        );

        // Public registration is always CITIZEN. Role from the client is ignored.
        u.setRole("CITIZEN");

        u.setFullName(ud.getFullName());
        u.setEmail(ud.getEmail());
        u.setPhone(ud.getPhone());
        u.setGender(ud.getGender());
        u.setBloodGroup(ud.getBloodGroup());
        u.setAge(ud.getAge());
        u.setAddress(ud.getAddress());
        u.setVillage(ud.getVillage());
        u.setTaluka(ud.getTaluka());
        u.setDistrict(ud.getDistrict());

        return userRepo.save(u);
    }

    @Override
    public User registerCitizenByAsha(UserDto ud, User asha) {
        User citizen = insert(ud);
        return citizen;
    }
    @Override
    public List<User> getAll() {
        return userRepo.findAll();
    }

    @Override
    public User search(Long id) {
        return userRepo.findById(id).orElse(null);
    }

    @Override
    public void delete(Long id) {
        userRepo.deleteById(id);
    }

    @Override
    public User update(User u) {

        User user = userRepo.findById(u.getId()).orElse(null);

        if(user != null) {
            user.setPassword(encoder.encode(u.getPassword()));
            return userRepo.save(user);
        }

        return null;
    }

    @Override
    public User searchByUsername(String uname) {
        return userRepo.findByUsername(uname).orElse(null);
    }
    @Override
    public User updateProfile(Long id, User u) {

        User user = userRepo.findById(id).orElse(null);

        if (user == null) {
            return null;
        }

        user.setFullName(u.getFullName());
        user.setEmail(u.getEmail());
        user.setPhone(u.getPhone());
        user.setGender(u.getGender());
        user.setBloodGroup(u.getBloodGroup());
        user.setAge(u.getAge());
        user.setAddress(u.getAddress());

        return userRepo.save(user);
    }
}