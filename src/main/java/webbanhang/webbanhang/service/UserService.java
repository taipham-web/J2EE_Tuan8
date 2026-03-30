package webbanhang.webbanhang.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import webbanhang.webbanhang.entity.Role;
import webbanhang.webbanhang.entity.User;
import webbanhang.webbanhang.repository.RoleRepository;
import webbanhang.webbanhang.repository.UserRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

	private static final String BCRYPT_PREFIX = "$2";

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RoleRepository roleRepository;

	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();


	public List<User> getAllUsers() {
		return userRepository.findAll();
	}

	public Optional<User> getUserById(Long id) {
		return userRepository.findById(id);
	}

	public Optional<User> getUserByEmail(String email) {
		if (email == null) {
			return Optional.empty();
		}
		return userRepository.findByEmailIgnoreCase(email.trim());
	}

	public boolean existsByEmail(String email) {
		if (email == null) {
			return false;
		}
		return userRepository.existsByEmailIgnoreCase(email.trim());
	}

	public User registerUser(String fullName, String email, String rawPassword) {
		User user = new User();
		user.setFullName(fullName);
		user.setEmail(email);
		user.setPassword(rawPassword);
		user.setRole(getOrCreateRole(Role.ROLE_USER));
		return saveUser(user);
	}

	public List<Role> getAllRoles() {
		ensureDefaultRoles();
		return roleRepository.findAll()
				.stream()
				.sorted(Comparator.comparing(Role::getName))
				.toList();
	}

	public void assignRoleById(User user, Long roleId) {
		if (user == null) {
			return;
		}
		if (roleId != null) {
			Optional<Role> role = roleRepository.findById(roleId);
			if (role.isPresent()) {
				user.setRole(role.get());
				return;
			}
		}
		user.setRole(getOrCreateRole(Role.ROLE_USER));
	}

	public Optional<User> authenticate(String email, String rawPassword) {
		if (email == null || rawPassword == null || rawPassword.isBlank()) {
			return Optional.empty();
		}

		return getUserByEmail(email)
				.filter(user -> user.getPassword() != null && passwordEncoder.matches(rawPassword, user.getPassword()));
	}

	public User findOrCreateOAuthUser(String fullName, String email) {
		String normalizedEmail = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
		if (normalizedEmail == null || normalizedEmail.isBlank()) {
			throw new IllegalArgumentException("Email khong hop le.");
		}

		Optional<User> existingUser = getUserByEmail(normalizedEmail);
		if (existingUser.isPresent()) {
			User user = existingUser.get();
			boolean shouldSave = false;
			if ((user.getFullName() == null || user.getFullName().isBlank()) && fullName != null && !fullName.isBlank()) {
				user.setFullName(fullName.trim());
				shouldSave = true;
			}
			if (user.getRole() == null) {
				user.setRole(getOrCreateRole(Role.ROLE_USER));
				shouldSave = true;
			}
			if (user.getPassword() == null || user.getPassword().isBlank()) {
				user.setPassword(UUID.randomUUID().toString());
				shouldSave = true;
			}
			return shouldSave ? saveUser(user) : user;
		}

		User newUser = new User();
		newUser.setEmail(normalizedEmail);
		newUser.setFullName((fullName == null || fullName.isBlank()) ? "Social User" : fullName.trim());
		newUser.setPassword(UUID.randomUUID().toString());
		newUser.setRole(getOrCreateRole(Role.ROLE_USER));
		return saveUser(newUser);
	}

	public User createDefaultAdminIfMissing(String fullName, String email, String rawPassword) {
		Role adminRole = getOrCreateRole(Role.ROLE_ADMIN);
		Optional<User> existingAdmin = getUserByEmail(email);
		if (existingAdmin.isPresent()) {
			User user = existingAdmin.get();
			if (user.getRole() == null || !adminRole.getName().equalsIgnoreCase(user.getRole().getName())) {
				user.setRole(adminRole);
			}
			if (user.getPassword() == null || user.getPassword().isBlank()) {
				user.setPassword(rawPassword);
			}
			return saveUser(user);
		}

		User admin = new User();
		admin.setFullName(fullName);
		admin.setEmail(email);
		admin.setPassword(rawPassword);
		admin.setRole(adminRole);
		return saveUser(admin);
	}

	public User saveUser(User user) {
		if (user.getEmail() != null) {
			user.setEmail(user.getEmail().trim().toLowerCase());
		}
		if (user.getFullName() != null) {
			user.setFullName(user.getFullName().trim());
		}
		if (user.getRole() == null) {
			user.setRole(getOrCreateRole(Role.ROLE_USER));
		} else if (user.getRole().getId() != null) {
			roleRepository.findById(user.getRole().getId()).ifPresent(user::setRole);
		} else if (user.getRole().getName() != null && !user.getRole().getName().isBlank()) {
			user.setRole(getOrCreateRole(user.getRole().getName()));
		} else {
			user.setRole(getOrCreateRole(Role.ROLE_USER));
		}

		if (user.getId() != null) {
			userRepository.findById(user.getId()).ifPresent(existingUser -> {
				if (user.getPassword() == null || user.getPassword().isBlank()) {
					user.setPassword(existingUser.getPassword());
				}
			});
		} else if (user.getPassword() == null || user.getPassword().isBlank()) {
			user.setPassword("12345678");
		}

		if (user.getPassword() != null && !user.getPassword().isBlank() && !isBcryptHashed(user.getPassword())) {
			user.setPassword(passwordEncoder.encode(user.getPassword()));
		}

		return userRepository.save(user);
	}

	public void deleteUser(Long id) {
		userRepository.deleteById(id);
	}

	private void ensureDefaultRoles() {
		getOrCreateRole(Role.ROLE_USER);
		getOrCreateRole(Role.ROLE_ADMIN);
	}

	private Role getOrCreateRole(String roleName) {
		String normalizedRoleName = normalizeRoleName(roleName);
		return roleRepository.findByNameIgnoreCase(normalizedRoleName)
				.orElseGet(() -> roleRepository.save(new Role(null, normalizedRoleName)));
	}

	private String normalizeRoleName(String roleName) {
		String normalized = roleName == null ? "" : roleName.trim().toUpperCase(Locale.ROOT);
		if (normalized.isBlank()) {
			return Role.ROLE_USER;
		}
		if (!normalized.startsWith(Role.PREFIX)) {
			normalized = Role.PREFIX + normalized;
		}
		return normalized;
	}

	private boolean isBcryptHashed(String value) {
		return value != null && value.startsWith(BCRYPT_PREFIX);
	}
}
