package com.spring.service;


import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
@Service
public class MyUserDetailsService implements UserDetailsService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
      
        String sql = "SELECT user_name, password, role FROM user WHERE user_name = ?";
        
        try {
            Map<String, Object> userMap = jdbcTemplate.queryForMap(sql, username);

         
            String userRole = (String) userMap.get("role"); 

            return User.builder()
                    .username((String) userMap.get("user_name"))
                    .password((String) userMap.get("password")) 
                    .authorities(userRole) 
                    .build();
        } catch (Exception e) {
          
            throw new UsernameNotFoundException("User not found with name: " + username);
        }
    }

}