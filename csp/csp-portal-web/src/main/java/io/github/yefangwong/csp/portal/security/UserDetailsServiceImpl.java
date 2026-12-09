package io.github.yefangwong.csp.portal.security;

import com.hongfang.csp.system.entity.SysRole;
import com.hongfang.csp.system.entity.SysUser;
import com.hongfang.csp.system.mapper.SysPermissionMapper;
import com.hongfang.csp.system.mapper.SysRoleMapper;
import com.hongfang.csp.system.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private static final String ROLE_PREFIX = "ROLE_";

    private final SysUserMapper sysUserMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysRoleMapper sysRoleMapper;

    @Autowired
    public UserDetailsServiceImpl(
            SysUserMapper sysUserMapper,
            SysPermissionMapper sysPermissionMapper,
            SysRoleMapper sysRoleMapper) {
        this.sysUserMapper = sysUserMapper;
        this.sysPermissionMapper = sysPermissionMapper;
        this.sysRoleMapper = sysRoleMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 1. 查詢使用者
        SysUser sysUser = sysUserMapper.getSysUserByUsername(username);
        if (sysUser == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }

        // 2. 判斷使用者狀態 (0：禁用，1：啟用，2：鎖定)
        boolean enabled = sysUser.getState() != null && sysUser.getState() == 1;
        boolean accountNonLocked = sysUser.getState() == null || sysUser.getState() != 2;

        // 3. 獲取使用者角色與權限編碼列表
        Set<SimpleGrantedAuthority> authorities = new LinkedHashSet<>();
        if (sysUser.getRoleId() != null) {
            SysRole sysRole = sysRoleMapper.getSysRoleById(sysUser.getRoleId());
            if (sysRole != null
                    && (sysRole.getState() == null || sysRole.getState() == 1)
                    && sysRole.getCode() != null
                    && !sysRole.getCode().trim().isEmpty()) {
                String normalizedRole = sysRole.getCode().trim().toUpperCase(Locale.ROOT);
                String authority = normalizedRole.startsWith(ROLE_PREFIX)
                        ? normalizedRole
                        : ROLE_PREFIX + normalizedRole;
                authorities.add(new SimpleGrantedAuthority(authority));
            }

            List<String> permissionCodes = sysPermissionMapper.getPermissionCodesByRoleId(sysUser.getRoleId());
            if (permissionCodes != null) {
                for (String code : permissionCodes) {
                    if (code != null && !code.trim().isEmpty()) {
                        authorities.add(new SimpleGrantedAuthority(code.trim()));
                    }
                }
            }
        }

        // 4. 回傳 UserDetails 對象
        return new User(
            sysUser.getUsername(),
            sysUser.getPassword(),
            enabled,
            true, // accountNonExpired
            true, // credentialsNonExpired
            accountNonLocked,
            new ArrayList<>(authorities)
        );
    }
}
