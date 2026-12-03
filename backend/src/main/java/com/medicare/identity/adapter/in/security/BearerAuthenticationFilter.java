package com.medicare.identity.adapter.in.security;

import com.medicare.identity.application.usecase.Authenticate;
import com.medicare.identity.domain.IdentityFailure;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public final class BearerAuthenticationFilter extends OncePerRequestFilter {
    private final Authenticate authenticate;
    public BearerAuthenticationFilter(Authenticate authenticate) { this.authenticate=authenticate; }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        response.setHeader("Cache-Control","no-store");
        response.setHeader("Pragma","no-cache");
        String header=request.getHeader("Authorization");
        if(header!=null) {
            try {
                if(!header.startsWith("Bearer ") || java.util.Collections.list(request.getHeaders("Authorization")).size()!=1)
                    throw new IdentityFailure("UNAUTHORIZED");
                var identity=authenticate.execute(header.substring(7));
                var auth=UsernamePasswordAuthenticationToken.authenticated(identity,null,
                        identity.roles().stream().map(r->new SimpleGrantedAuthority("ROLE_"+r)).toList());
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch(IdentityFailure ex) { unauthorized(response); return; }
            catch(Exception ex) { response.setStatus(503); response.setContentType("application/json");
                response.getWriter().write("{\"code\":\"UNAVAILABLE\",\"message\":\"Authentication unavailable\"}"); return; }
        }
        chain.doFilter(request,response);
    }
    public static void unauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(401); response.setHeader("WWW-Authenticate","Bearer"); response.setContentType("application/json");
        response.getWriter().write("{\"code\":\"UNAUTHORIZED\",\"message\":\"Authentication failed\"}");
    }
}
