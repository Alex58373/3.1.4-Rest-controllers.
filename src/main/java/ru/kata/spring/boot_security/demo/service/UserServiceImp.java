package ru.kata.spring.boot_security.demo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.kata.spring.boot_security.demo.dao.UserDao;
import ru.kata.spring.boot_security.demo.dto.UserDTO;
import ru.kata.spring.boot_security.demo.model.Role;
import ru.kata.spring.boot_security.demo.model.User;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserServiceImp implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImp.class);

    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserServiceImp(UserDao userDao, PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> listUsers() {
        logger.info("Получение списка всех пользователей");
        return userDao.listUsers();
    }

    @Override
    @Transactional
    public UserDTO addUserService(UserDTO userDTO) {
        validateUserDTO(userDTO, true);

        String username = userDTO.getUsername().trim();
        if (userDao.findByUsername(username) != null) {
            throw new RuntimeException("Пользователь с username '" + username + "' уже существует");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        user.setName(userDTO.getName());
        user.setAge(userDTO.getAge());
        user.setGender(userDTO.getGender());
        user.setWork(userDTO.getWork());

        user.setRoles(getRolesFromIds(userDTO.getRoleIds()));

        userDao.addUser(user);
        logger.info("Пользователь создан: {}", username);

        return new UserDTO(user);
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserById(Integer id) {
        logger.info("Получение пользователя по id: {}", id);
        if (id == null) {
            throw new IllegalArgumentException("ID пользователя не может быть null");
        }

        User user = userDao.getUserById(id);
        if (user == null) {
            throw new EntityNotFoundException("Пользователь с id " + id + " не найден");
        }
        return user;
    }

    @Override
    @Transactional
    public void deleteUserById(int id) {
        logger.info("Удаление пользователя по id: {}", id);
        userDao.deleteUserById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        logger.debug("Поиск пользователя по username: {}", username);
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        return userDao.findByUsername(username.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Role> getAllRoles() {
        logger.debug("Получение всех ролей");
        return userDao.getAllRoles();
    }

    @Override
    @Transactional
    public User updateUserFromDTO(Integer id, UserDTO userDTO) {
        logger.info("Обновление пользователя: id={}", id);

        validateUserDTO(userDTO, false);

        User existingUser = getUserById(id);

        String newUsername = userDTO.getUsername().trim();
        if (!existingUser.getUsername().equals(newUsername)) {
            if (userDao.findByUsername(newUsername) != null) {
                throw new RuntimeException("Пользователь с username '" + newUsername + "' уже существует");
            }
            existingUser.setUsername(newUsername);
        }

        existingUser.setName(userDTO.getName());
        existingUser.setAge(userDTO.getAge());
        existingUser.setGender(userDTO.getGender());
        existingUser.setWork(userDTO.getWork());

        if (userDTO.getPassword() != null && !userDTO.getPassword().trim().isEmpty()) {
            existingUser.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        }

        if (userDTO.getRoleIds() != null && !userDTO.getRoleIds().isEmpty()) {
            existingUser.setRoles(getRolesFromIds(userDTO.getRoleIds()));
        }

        userDao.addUser(existingUser);
        logger.info("Пользователь обновлен: id={}", id);

        return existingUser;
    }

    private Set<Role> getRolesFromIds(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            Role defaultRole = userDao.findRoleByName("ROLE_USER");
            if (defaultRole == null) {
                throw new RuntimeException("Роль ROLE_USER не найдена");
            }
            return Set.of(defaultRole);
        }

        return roleIds.stream()
                .map(roleId -> userDao.findRoleById(roleId.intValue()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private void validateUserDTO(UserDTO userDTO, boolean isNew) {
        if (userDTO == null) {
            throw new IllegalArgumentException("UserDTO не может быть null");
        }

        String username = userDTO.getUsername();
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username обязателен");
        }

        if (username.trim().length() < 3) {
            throw new IllegalArgumentException("Username должен быть не менее 3 символов");
        }

        if (username.trim().length() > 50) {
            throw new IllegalArgumentException("Username должен быть не более 50 символов");
        }

        if (isNew && (userDTO.getPassword() == null || userDTO.getPassword().trim().isEmpty())) {
            throw new IllegalArgumentException("Password обязателен для нового пользователя");
        }

        if (userDTO.getPassword() != null && userDTO.getPassword().trim().length() < 4) {
            throw new IllegalArgumentException("Password должен быть не менее 4 символов");
        }
    }
}