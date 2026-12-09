package io.github.yefangwong.csp.portal.security;

import com.hongfang.csp.system.entity.SysRole;
import com.hongfang.csp.system.entity.SysUser;
import com.hongfang.csp.system.mapper.SysPermissionMapper;
import com.hongfang.csp.system.mapper.SysRoleMapper;
import com.hongfang.csp.system.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserDetailsServiceImplTest {

    private UserDetailsServiceImpl createService(
            SysUser expectedUser,
            SysRole expectedRole,
            List<String> expectedPermissions) {
        SysUserMapper userMapper = (SysUserMapper) Proxy.newProxyInstance(
                SysUserMapper.class.getClassLoader(),
                new Class<?>[]{SysUserMapper.class},
                (proxy, method, args) -> {
                    if ("getSysUserByUsername".equals(method.getName())) {
                        return expectedUser;
                    }
                    return null;
                });

        SysRoleMapper roleMapper = id -> expectedRole;

        SysPermissionMapper permissionMapper = (SysPermissionMapper) Proxy.newProxyInstance(
                SysPermissionMapper.class.getClassLoader(),
                new Class<?>[]{SysPermissionMapper.class},
                (proxy, method, args) -> {
                    if ("getPermissionCodesByRoleId".equals(method.getName())) {
                        return expectedPermissions;
                    }
                    return Collections.emptyList();
                });

        return new UserDetailsServiceImpl(userMapper, permissionMapper, roleMapper);
    }

    @Test
    void loadAdminUserIncludesRoleAdminAndPermissions() {
        SysUser user = new SysUser();
        user.setUsername("admin@madaga.com");
        user.setPassword("hashed-pwd");
        user.setState(1);
        user.setRoleId(1L);

        SysRole role = new SysRole();
        role.setId(1L);
        role.setCode("admin");
        role.setState(1);

        UserDetailsServiceImpl service = createService(
                user, role, Arrays.asList("system:management", "sys:user:info"));

        UserDetails details = service.loadUserByUsername("admin@madaga.com");

        assertTrue(details.isEnabled());
        assertTrue(details.isAccountNonLocked());
        Set<String> authorities = details.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        assertTrue(authorities.contains("ROLE_ADMIN"));
        assertTrue(authorities.contains("system:management"));
        assertTrue(authorities.contains("sys:user:info"));
    }

    @Test
    void loadUserWithDisabledRoleSkipsRoleAuthority() {
        SysUser user = new SysUser();
        user.setUsername("tester@madaga.com");
        user.setPassword("hashed-pwd");
        user.setState(1);
        user.setRoleId(2L);

        SysRole disabledRole = new SysRole();
        disabledRole.setId(2L);
        disabledRole.setCode("admin");
        disabledRole.setState(0);

        UserDetailsServiceImpl service = createService(
                user, disabledRole, Collections.singletonList("sys:user:info"));

        UserDetails details = service.loadUserByUsername("tester@madaga.com");

        Set<String> authorities = details.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        assertFalse(authorities.contains("ROLE_ADMIN"));
        assertEquals(Collections.singleton("sys:user:info"), authorities);
    }

    @Test
    void loadLockedUserMarksAccountLockedAndDisabled() {
        SysUser user = new SysUser();
        user.setUsername("locked@madaga.com");
        user.setPassword("hashed-pwd");
        user.setState(2);
        user.setRoleId(null);

        UserDetailsServiceImpl service = createService(user, null, Collections.emptyList());

        UserDetails details = service.loadUserByUsername("locked@madaga.com");

        assertFalse(details.isEnabled());
        assertFalse(details.isAccountNonLocked());
        assertTrue(details.getAuthorities().isEmpty());
    }

    @Test
    void loadMissingUserThrowsUsernameNotFoundException() {
        UserDetailsServiceImpl service = createService(null, null, Collections.emptyList());

        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername("missing@madaga.com"));
    }
}