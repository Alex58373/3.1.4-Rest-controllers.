package ru.kata.spring.boot_security.demo.service;

import ru.kata.spring.boot_security.demo.dto.UserDTO;
import ru.kata.spring.boot_security.demo.model.Role;
import ru.kata.spring.boot_security.demo.model.User;

import java.util.List;
import java.util.Set;

public interface UserService {
    List<User> listUsers();

    UserDTO addUserService(UserDTO userDTO);

    User getUserById(Integer id);

    void deleteUserById(int id);

    User findByUsername(String username);

    Set<Role> getAllRoles();

    User updateUserFromDTO(Integer id, UserDTO userDTO);
}
