package com.calclogic.adapter;

import com.calclogic.entity.Usuario;
import org.calclogic.kernel.spi.KernelContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.servlet.handler.HandlerInterceptorAdapter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Spring MVC interceptor that binds {@link LegacyTheoryContext} into {@link KernelContextHolder}
 * and the authenticated user's login into {@link LegacyUserContext} for the duration of each HTTP request.
 */
public class KernelContextInterceptor extends HandlerInterceptorAdapter {

    @Autowired
    private LegacyTheoryContext legacyTheoryContext;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        HttpSession session = request.getSession(false);
        String login = null;
        if (session != null) {
            Object u = session.getAttribute("user");
            if (u instanceof Usuario) {
                login = ((Usuario) u).getLogin();
            }
        }
        LegacyUserContext.set(login);
        KernelContextHolder.set(legacyTheoryContext);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        KernelContextHolder.clear();
        LegacyUserContext.clear();
    }
}
