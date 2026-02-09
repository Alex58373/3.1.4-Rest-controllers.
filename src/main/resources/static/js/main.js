class UserManagementSPA {
    constructor() {
        this.apiBaseUrl = '/api';
        this.currentUser = null;
        this.users = [];
        this.roles = [];

        this.init();
    }

    async init() {
        await Promise.all([
            this.loadCurrentUser(),
            this.loadRoles(),
            this.loadUsers()
        ]);
        this.setupEventListeners();
        this.updateUI();
        this.renderRoleCheckboxes('createRolesContainer', []);
    }

    // Общая функция для API запросов с обработкой пустых ответов
    async apiCall(endpoint, options = {}) {
        const response = await fetch(`${this.apiBaseUrl}${endpoint}`, {
            credentials: 'include',
            headers: {
                'Content-Type': 'application/json',
                ...options.headers
            },
            ...options
        });

        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(errorText || `Ошибка ${response.status}`);
        }

        // Проверяем Content-Type для DELETE запросов
        const contentType = response.headers.get('content-type');
        if (contentType && contentType.includes('application/json')) {
            return response.json();
        } else {
            // Для пустых ответов (например, DELETE)
            const text = await response.text();
            return text || null;
        }
    }

    async loadCurrentUser() {
        try {
            this.currentUser = await this.apiCall('/user/current');
        } catch (error) {
            console.error('Error loading current user:', error);
        }
    }

    async loadUsers() {
        try {
            this.users = await this.apiCall('/admin/users');
            this.renderUsersTable();
        } catch (error) {
            console.error('Error loading users:', error);
            this.showNotification('Ошибка при загрузке пользователей', 'error');
        }
    }

    async loadRoles() {
        try {
            this.roles = await this.apiCall('/admin/roles');
        } catch (error) {
            console.error('Error loading roles:', error);
            this.showNotification('Ошибка при загрузке ролей', 'error');
        }
    }

    renderUsersTable() {
        const tbody = document.querySelector('#usersTable tbody');
        if (!tbody) return;

        tbody.innerHTML = this.users.map(user => `
            <tr>
                <td>${user.id}</td>
                <td>${user.username}</td>
                <td>${user.name || ''}</td>
                <td>${user.age || ''}</td>
                <td>${user.gender || ''}</td>
                <td>${user.work || ''}</td>
                <td>${user.roles.map(r => r.name.replace('ROLE_', '')).join(', ')}</td>
                <td>
                    <button class="btn-edit" onclick="app.showEditModal(${user.id})">Edit</button>
                </td>
                <td>
                    <button class="btn-delete" onclick="app.showDeleteModal(${user.id})">Delete</button>
                </td>
            </tr>
        `).join('');
    }

    async showEditModal(userId) {
        try {
            const user = await this.apiCall(`/admin/users/${userId}`);

            document.getElementById('editUserId').value = user.id;
            document.getElementById('editUsername').value = user.username;
            document.getElementById('editName').value = user.name || '';
            document.getElementById('editAge').value = user.age || '';
            document.getElementById('editGender').value = user.gender || '';
            document.getElementById('editWork').value = user.work || '';
            document.getElementById('editPassword').value = '';

            const roleIds = user.roles.map(r => r.id);
            this.renderRoleCheckboxes('editRolesContainer', roleIds);

            new bootstrap.Modal(document.getElementById('editUserModal')).show();
        } catch (error) {
            console.error('Error loading user for edit:', error);
            this.showNotification('Ошибка при загрузке данных пользователя', 'error');
        }
    }

    async showDeleteModal(userId) {
        try {
            const user = await this.apiCall(`/admin/users/${userId}`);

            document.getElementById('deleteUserIdDisplay').value = user.id;
            document.getElementById('deleteUsernameDisplay').value = user.username;
            document.getElementById('deleteNameDisplay').value = user.name || '';
            document.getElementById('deleteAgeDisplay').value = user.age || '';
            document.getElementById('deleteGenderDisplay').value = user.gender || '';
            document.getElementById('deleteWorkDisplay').value = user.work || '';
            document.getElementById('deleteUserId').value = user.id;

            this.renderDeleteRoles(user.roles);
            new bootstrap.Modal(document.getElementById('deleteUserModal')).show();
        } catch (error) {
            console.error('Error loading user for delete:', error);
            this.showNotification('Ошибка при загрузке данных пользователя', 'error');
        }
    }

    renderDeleteRoles(roles) {
        const container = document.getElementById('deleteRolesDisplay');
        if (!container) return;

        container.innerHTML = roles.map(role => `
            <div class="form-check">
                <input class="form-check-input" type="checkbox"
                       id="delete_role_${role.id}"
                       checked disabled
                       style="cursor: default;">
                <label class="form-check-label" for="delete_role_${role.id}"
                       style="cursor: default;">
                    ${role.name.replace('ROLE_', '')}
                </label>
            </div>
        `).join('');
    }

    renderRoleCheckboxes(containerId, selectedRoleIds) {
        const container = document.getElementById(containerId);
        if (!container) return;

        container.innerHTML = this.roles.map(role => `
            <div class="form-check">
                <input class="form-check-input" type="checkbox" 
                       name="selectedRoles" value="${role.id}" 
                       id="role_${role.id}_${containerId}"
                       ${selectedRoleIds.includes(role.id) ? 'checked' : ''}>
                <label class="form-check-label" for="role_${role.id}_${containerId}">
                    ${role.name.replace('ROLE_', '')}
                </label>
            </div>
        `).join('');
    }

    async createUser(event) {
        event.preventDefault();

        const form = event.target;
        const submitButton = form.querySelector('button[type="submit"]');

        submitButton.disabled = true;
        submitButton.textContent = 'Creating...';

        try {
            const formData = new FormData(form);
            const selectedRoles = Array.from(
                document.querySelectorAll('#createRolesContainer input[name="selectedRoles"]:checked')
            ).map(cb => parseInt(cb.value));

            const userData = {
                username: formData.get('username'),
                password: formData.get('password'),
                name: formData.get('name'),
                age: formData.get('age') ? parseInt(formData.get('age')) : null,
                gender: formData.get('gender'),
                work: formData.get('work'),
                roleIds: selectedRoles
            };

            await this.apiCall('/admin/users', {
                method: 'POST',
                body: JSON.stringify(userData)
            });

            form.reset();
            this.renderRoleCheckboxes('createRolesContainer', []);
            this.showNotification('Пользователь успешно создан!', 'success');

            if (window.app && window.app.showTab) {
                window.app.showTab('users-table');
            }

            await this.loadUsers();
        } catch (error) {
            this.showNotification(`Ошибка: ${error.message}`, 'error');
        } finally {
            submitButton.disabled = false;
            submitButton.textContent = 'Add new user';
        }
    }

    async updateUser(event) {
        event.preventDefault();

        const form = event.target;
        const submitButton = form.querySelector('button[type="submit"]');
        submitButton.disabled = true;
        submitButton.textContent = 'Saving...';

        try {
            const userId = document.getElementById('editUserId').value;
            const formData = new FormData(form);
            const selectedRoles = Array.from(
                document.querySelectorAll('#editRolesContainer input[name="selectedRoles"]:checked')
            ).map(cb => parseInt(cb.value));

            const userData = {
                username: formData.get('username'),
                password: formData.get('password') || null,
                name: formData.get('name'),
                age: formData.get('age') ? parseInt(formData.get('age')) : null,
                gender: formData.get('gender'),
                work: formData.get('work'),
                roleIds: selectedRoles
            };

            await this.apiCall(`/admin/users/${userId}`, {
                method: 'PUT',
                body: JSON.stringify(userData)
            });

            bootstrap.Modal.getInstance(document.getElementById('editUserModal')).hide();
            await this.loadUsers();
            this.showNotification('Пользователь успешно обновлен!', 'success');
        } catch (error) {
            this.showNotification(`Ошибка: ${error.message}`, 'error');
        } finally {
            submitButton.disabled = false;
            submitButton.textContent = 'Edit';
        }
    }

    async deleteUser() {
        const deleteButton = document.getElementById('confirmDeleteBtn');
        const userId = document.getElementById('deleteUserId').value;

        deleteButton.disabled = true;
        deleteButton.textContent = 'Deleting...';

        try {
            // DELETE запрос может возвращать пустой ответ
            await this.apiCall(`/admin/users/${userId}`, {
                method: 'DELETE'
            });

            const modal = bootstrap.Modal.getInstance(document.getElementById('deleteUserModal'));
            if (modal) modal.hide();

            await this.loadUsers();
            this.showNotification('Пользователь успешно удален!', 'success');
        } catch (error) {
            this.showNotification(`Ошибка: ${error.message}`, 'error');
        } finally {
            deleteButton.disabled = false;
            deleteButton.textContent = 'Delete';
        }
    }

    setupEventListeners() {
        document.getElementById('createUserForm')?.addEventListener('submit',
            (e) => this.createUser(e));

        document.getElementById('editUserForm')?.addEventListener('submit',
            (e) => this.updateUser(e));

        document.getElementById('confirmDeleteBtn')?.addEventListener('click',
            () => this.deleteUser());
    }

    updateUI() {
        if (this.currentUser) {
            const userInfo = document.getElementById('currentUserInfo');
            if (userInfo) {
                const roles = this.currentUser.roles.map(r => r.name.replace('ROLE_', '')).join(', ');
                userInfo.textContent = `${this.currentUser.username} with roles: ${roles}`;
            }
        }
    }

    showNotification(message, type = 'info') {
        const container = document.getElementById('notificationContainer');
        if (!container) return;

        container.innerHTML = `
            <div class="alert alert-${type === 'error' ? 'danger' : type} alert-dismissible fade show">
                ${message}
                <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
            </div>
        `;

        setTimeout(() => {
            container.innerHTML = '';
        }, 5000);
    }
}

window.UserManagementSPA = UserManagementSPA;