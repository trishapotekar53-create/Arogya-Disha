package com.innovation.lombokprg.config;

import java.util.Date;

import org.springframework.stereotype.Component;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;


@Component
public class JwtUtil {


    private final String SECRET_KEY =
            "myhospitalmanagementsystemsecretkey123456789";


    public String generateToken(String username,String role) {

        return Jwts.builder()
                .setSubject(username)
                .claim("role", role)
                .setIssuedAt(new Date())
                .setExpiration(
                    new Date(System.currentTimeMillis()+1000*60*60*10)
                )
                .signWith(
                    SignatureAlgorithm.HS256,
                    SECRET_KEY
                )
                .compact();
    }



    public String extractUsername(String token){

        return Jwts.parser()
                .setSigningKey(SECRET_KEY)
                .parseClaimsJws(token)
                .getBody()
                .getSubject();

    }



    public String extractRole(String token){

        return (String) Jwts.parser()
                .setSigningKey(SECRET_KEY)
                .parseClaimsJws(token)
                .getBody()
                .get("role");

    }



    public boolean validateToken(String token){

        try{

            Jwts.parser()
            .setSigningKey(SECRET_KEY)
            .parseClaimsJws(token);

            return true;

        }
        catch(Exception e){

            return false;

        }

    }

}