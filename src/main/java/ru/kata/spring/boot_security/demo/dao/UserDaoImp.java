package ru.kata.spring.boot_security.demo.dao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.kata.spring.boot_security.demo.model.Role;
import ru.kata.spring.boot_security.demo.model.User;

import javax.persistence.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class UserDaoImp implements UserDao {

    private static final Logger logger = LoggerFactory.getLogger(UserDaoImp.class);

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void addUser(User user) {
        if (user.getId() == null && findByUsername(user.getUsername()) != null) {
            throw new RuntimeException("User already exists");
        }
        if (user.getRoles() != null) {
            Set<Role> managedRoles = new HashSet<>();
            for (Role role : user.getRoles()) {
                if (role.getId() != null) {
                    Role existing = entityManager.find(Role.class, role.getId());
                    if (existing != null) managedRoles.add(existing);
                }
            }
            user.setRoles(managedRoles);
        }
        logger.info("Сохраняем нового пользователя id = {}, username = {}. ", user.getId(),  user.getUsername());
        entityManager.persist(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> listUsers() {
        try {
            TypedQuery<User> query = entityManager.createQuery(
                    "SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roles ORDER BY u.id", User.class);

            List<User> users = query.getResultList();
            logger.info("Получено {} пользователей с указанием их ролей", users.size());
            return users;

        } catch (Exception e) {
            logger.error("Ошибка при поиске списка пользователей: {}", e.getMessage(), e);
            throw new RuntimeException("Ошибка при получении списка пользователей: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserById(int id) {
        try {
            TypedQuery<User> query = entityManager.createQuery(
                    "SELECT u FROM User u LEFT JOIN FETCH u.roles WHERE u.id = :id", User.class);
            query.setParameter("id", id);

            User user = query.getSingleResult();
            logger.info("Пользователь найден: id={}, username={}, roles count={}",
                    user.getId(), user.getUsername(), user.getRoles().size());
            return user;

        } catch (NoResultException e) {
            logger.warn("Пользователь по id: {} не найден", id);
            throw new EntityNotFoundException("Пользователь не найден с id: " + id);
        } catch (Exception e) {
            logger.error("Ошибка при поиске пользователя по id {}: {}", id, e.getMessage(), e);
            throw new RuntimeException("Ошибка при поиске пользователя: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional
    public void deleteUserById(int id) {
        try {
            Long count = entityManager.createQuery(
                            "SELECT COUNT(u) FROM User u WHERE u.id = :id", Long.class)
                    .setParameter("id", id)
                    .getSingleResult();

            if (count == 0) {
                logger.warn("Попытка удалить несуществующего пользователя с id: {}", id);
                return;
            }
            User user = entityManager.createQuery(
                            "SELECT u FROM User u LEFT JOIN FETCH u.roles WHERE u.id = :id", User.class)
                    .setParameter("id", id)
                    .getSingleResult();

            String username = user.getUsername();
            logger.debug("Найден пользователь для удаления: id={}, username={}", id, username);

            Query deleteRolesQuery = entityManager.createNativeQuery(
                    "DELETE FROM users_roles WHERE user_id = :userId");
            deleteRolesQuery.setParameter("userId", id);
            int deletedRoles = deleteRolesQuery.executeUpdate();
            logger.debug("Удалено {} связей с ролями для пользователя id={}", deletedRoles, id);

            Query deleteUserQuery = entityManager.createQuery(
                    "DELETE FROM User u WHERE u.id = :id");
            deleteUserQuery.setParameter("id", id);
            int deletedUsers = deleteUserQuery.executeUpdate();

            if (deletedUsers == 0) {
                logger.warn("Пользователь с id={} уже был удален или не найден", id);
            } else {
                logger.info("Пользователь успешно удален: id={}, username={}", id, username);
            }
            entityManager.clear();

        } catch (NoResultException e) {
            logger.warn("Пользователь с id={} не найден при удалении", id);
        } catch (Exception e) {
            logger.error("Ошибка при удалении пользователя с id {}: {}", id, e.getMessage(), e);
            throw new RuntimeException("Ошибка при удалении пользователя: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        try {
            TypedQuery<User> query = entityManager.createQuery(
                    "SELECT u FROM User u LEFT JOIN FETCH u.roles WHERE u.username = :username", User.class);
            query.setParameter("username", username);

            User user = query.getSingleResult();
            logger.debug("Найденый user: {} по id: {}", username, user.getId());
            return user;

        } catch (NoResultException e) {
            logger.debug("Пользователь с username: {} не найден", username);
            return null;
        } catch (Exception e) {
            logger.error("Ошибка при поиске пользователя по username {}: {}", username, e.getMessage(), e);
            return null;
        }
    }

    @Override
    @Transactional
    public void addRole(Role role) {
        try {
            if (role.getName() == null || role.getName().trim().isEmpty()) {
                throw new IllegalArgumentException("Role name cannot be empty");
            }

            String roleName = role.getName().trim();
            if (!roleName.startsWith("ROLE_")) {
                roleName = "ROLE_" + roleName;
                role.setName(roleName);
            }
            Role existingRole = findRoleByName(roleName);
            if (existingRole != null) {
                logger.info("Роль уже существует: name={}, id={}", roleName, existingRole.getId());
                return;
            }

            logger.debug("Сохранная новая роль: {}", roleName);
            entityManager.persist(role);
            entityManager.flush();

            logger.info("Role сохранена: name={}, id={}", roleName, role.getId());

        } catch (PersistenceException e) {
            logger.error("PersistenceException при добавлении role: {}", e.getMessage(), e);
            if (e.getCause() != null) {
                logger.error("Причина: {}", e.getCause().getMessage());
            }
            throw new RuntimeException("Ошибка базы данных при добавлении роли: " +
                    (e.getCause() != null ? e.getCause().getMessage() : e.getMessage()), e);
        } catch (Exception e) {
            logger.error("Непредвиденная ошибка при добавлении role: {}", e.getMessage(), e);
            throw new RuntimeException("Ошибка при добавлении роли: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Role> listRoles() {
        try {
            TypedQuery<Role> query = entityManager.createQuery(
                    "SELECT r FROM Role r ORDER BY r.id", Role.class);
            List<Role> roles = query.getResultList();
            logger.info("Извлеченные {} roles", roles.size());
            return roles;
        } catch (Exception e) {
            logger.error("Ошибка при поиске списка roles: {}", e.getMessage(), e);
            throw new RuntimeException("Ошибка при получении списка ролей: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Role findRoleById(Integer id) {
        logger.debug("Выбор role по id: {}", id);
        try {
            Role role = entityManager.find(Role.class, id);
            if (role != null) {
                logger.debug("Role найдена: id={}, name={}", id, role.getName());
            } else {
                logger.debug("Role по id: {} не найдена.", id);
            }
            return role;
        } catch (Exception e) {
            logger.error("Ошибка при поиске role по id {}: {}.", id, e.getMessage(), e);
            throw new RuntimeException("Ошибка при поиске роли: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Role findRoleByName(String name) {
        logger.debug("Поиск role по name: {}", name);
        try {
            if (name == null || name.trim().isEmpty()) {
                return null;
            }

            String roleName = name.trim();
            if (!roleName.startsWith("ROLE_")) {
                roleName = "ROLE_" + roleName;
            }

            TypedQuery<Role> query = entityManager.createQuery(
                    "SELECT r FROM Role r WHERE r.name = :name", Role.class);
            query.setParameter("name", roleName);

            return query.getSingleResult();

        } catch (NoResultException e) {
            logger.debug("Role по name: {} не найдена", name);
            return null;
        } catch (Exception e) {
            logger.error("Ошибка поиска role по name {}: {}", name, e.getMessage(), e);
            return null;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Role> getAllRoles() {
        try {
            List<Role> roles = listRoles();
            Set<Role> roleSet = roles.stream().collect(Collectors.toSet());
            logger.debug("Преобразование {} roles в Set", roleSet.size());
            return roleSet;
        } catch (Exception e) {
            logger.error("Ошибка при получении всех roles в виде Set: {}", e.getMessage(), e);
            throw new RuntimeException("Ошибка при получении ролей: " + e.getMessage(), e);
        }
    }
}
