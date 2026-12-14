package com.calclogic.adapter;

import com.calclogic.entity.Simbolo;
import com.calclogic.entity.Usuario;
import org.calclogic.kernel.spi.KernelContextHolder;
import org.calclogic.kernel.spi.SymbolDef;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.ModelMap;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.handler.HandlerInterceptorAdapter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.List;

/**
 * Spring MVC interceptor that:
 * 1. Binds {@link LegacyTheoryContext} into {@link KernelContextHolder} and the authenticated user
 *    into {@link LegacyUserContext} for the duration of each HTTP request.
 * 2. Adapts legacy model attributes (`simboloManager`, `predicadoManager`, `transOp`) to kernel SPI
 *    types before JSP rendering so legacy views calling `Term.toStringLaTeX*` work seamlessly.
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
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) {
        if (modelAndView == null || modelAndView.getModelMap() == null) {
            return;
        }
        ModelMap model = modelAndView.getModelMap();
        if (model.containsKey("simboloManager")) {
            model.put("simboloManager", legacyTheoryContext.getSymbols());
        }
        if (model.containsKey("predicadoManager")) {
            model.put("predicadoManager", legacyTheoryContext.getAbbreviations());
        }
        Object rawTransOp = model.get("transOp");
        if (rawTransOp instanceof List) {
            List<?> raw = (List<?>) rawTransOp;
            List<SymbolDef> converted = new ArrayList<SymbolDef>(raw.size());
            for (Object item : raw) {
                if (item instanceof Simbolo) {
                    converted.add(LegacySymbolRegistryAdapter.toSymbolDef((Simbolo) item));
                } else if (item instanceof SymbolDef) {
                    converted.add((SymbolDef) item);
                }
            }
            model.put("transOp", converted);
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        KernelContextHolder.clear();
        LegacyUserContext.clear();
    }
}
