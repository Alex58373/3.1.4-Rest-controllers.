package ru.kata.spring.boot_security.demo.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.kata.spring.boot_security.demo.dto.UserDTO;
import ru.kata.spring.boot_security.demo.model.Role;
import ru.kata.spring.boot_security.demo.model.User;
import ru.kata.spring.boot_security.demo.service.UserService;

import javax.validation.Valid;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class AdminRestController {

    Logger logger = LoggerFactory.getLogger(AdminRestController.class);

    private final UserService userService;

    @Autowired
    public AdminRestController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/user/current")
    public User getCurrentUser(@AuthenticationPrincipal User currentUser) {
        logger.info("Получаем текущего пользователя id={}, username={}.", currentUser.getId(), currentUser.getUsername());
        return currentUser;
    }

    @GetMapping("/admin/users")
    public List<User> getAllUsers() {
        logger.info("Получаем всех пользователей.");
        return userService.listUsers();
    }

    @GetMapping("/admin/users/{id}")
    public User getUserById(@PathVariable Integer id) {
        logger.info("Получаем пользователя по id = {}.", id);
        return  userService.getUserById(id);
    }

    @PostMapping("/admin/users")
    public UserDTO createUser(@Valid @RequestBody UserDTO userDTO) {
        logger.info("Создать нового пользователя.");
        return userService.addUserService(userDTO);
    }

    @PutMapping("/admin/users/{id}")
    public User updateUser(@PathVariable Integer id, @Valid @RequestBody UserDTO userDTO) {
        logger.info("Edit пользователя id = {}, username={}.", id, userDTO.getUsername());
        return userService.updateUserFromDTO(id, userDTO);
    }

    @DeleteMapping("/admin/users/{id}")
    public void deleteUser(@PathVariable Integer id) {
                User user = userService.getUserById(id);
                logger.info("Удаляем пользователя: id={}, username={}", id, user.getUsername());
                userService.deleteUserById(id);
    }

    @GetMapping("/admin/roles")
    public Set<Role> getAllRoles() {
        logger.info("Получаем все роли.");
        return userService.getAllRoles();
    }
}