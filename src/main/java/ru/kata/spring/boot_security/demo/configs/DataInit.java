package ru.kata.spring.boot_security.demo.configs;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import ru.kata.spring.boot_security.demo.dao.UserDao;
import ru.kata.spring.boot_security.demo.model.Role;
import ru.kata.spring.boot_security.demo.model.User;

import java.util.HashSet;
import java.util.Set;

@Component
public class DataInit implements CommandLineRunner {

    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public DataInit(UserDao userDao, PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        System.out.println("=== CHECKING INITIAL DATA ===");

        try {
            // Создаем роли, если их нет
            createRoles();

            // Создаем пользователей, если их нет
            createUsers();

            System.out.println("=== INITIAL DATA CHECK COMPLETE ===");
        } catch (Exception e) {
            System.err.println("Error during data initialization: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void createRoles() {
        try {
            Role roleUser = userDao.findRoleByName("ROLE_USER");
            if (roleUser == null) {
                System.out.println("Creating ROLE_USER...");
                roleUser = new Role("ROLE_USER");
                userDao.addRole(roleUser);
                System.out.println("ROLE_USER created successfully");
            } else {
                System.out.println("ROLE_USER already exists");
            }

            Role roleAdmin = userDao.findRoleByName("ROLE_ADMIN");
            if (roleAdmin == null) {
                System.out.println("Creating ROLE_ADMIN...");
                roleAdmin = new Role("ROLE_ADMIN");
                userDao.addRole(roleAdmin);
                System.out.println("ROLE_ADMIN created successfully");
            } else {
                System.out.println("ROLE_ADMIN already exists");
            }
        } catch (Exception e) {
            System.err.println("Error creating roles: " + e.getMessage());
        }
    }

    private void createUsers() {
        try {
            // Создаем обычного пользователя
            if (userDao.findByUsername("user") == null) {
                System.out.println("Creating user 'user'...");

                Role roleUser = userDao.findRoleByName("ROLE_USER");
                if (roleUser == null) {
                    throw new RuntimeException("ROLE_USER not found");
                }

                User user = new User();
                user.setUsername("user");
                user.setPassword(passwordEncoder.encode("user"));
                user.setName("Иван");
                user.setAge(25);
                user.setGender("Мужской");
                user.setWork("Программист");

                Set<Role> userRoles = new HashSet<>();
                userRoles.add(roleUser);
                user.setRoles(userRoles);

                userDao.addUser(user);
                System.out.println("User 'user' created successfully");
            } else {
                System.out.println("User 'user' already exists");
            }

            // Создаем администратора
            if (userDao.findByUsername("admin") == null) {
                System.out.println("Creating user 'admin'...");

                Role roleUser = userDao.findRoleByName("ROLE_USER");
                Role roleAdmin = userDao.findRoleByName("ROLE_ADMIN");

                if (roleUser == null || roleAdmin == null) {
                    throw new RuntimeException("Required roles not found");
                }

                User admin = new User();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin"));
                admin.setName("Анна");
                admin.setAge(30);
                admin.setGender("Женский");
                admin.setWork("Менеджер");

                Set<Role> adminRoles = new HashSet<>();
                adminRoles.add(roleUser);
                adminRoles.add(roleAdmin);
                admin.setRoles(adminRoles);

                userDao.addUser(admin);
                System.out.println("User 'admin' created successfully");
            } else {
                System.out.println("User 'admin' already exists");
            }
        } catch (Exception e) {
            System.err.println("Error creating users: " + e.getMessage());
        }
    }
}