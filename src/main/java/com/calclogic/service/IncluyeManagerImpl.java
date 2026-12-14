/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.calclogic.service;

import com.calclogic.dao.IncluyeDAO;
import com.calclogic.entity.Incluye;
import com.calclogic.entity.Teoria;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IncluyeManagerImpl implements IncluyeManager {
       
    @Autowired
    private IncluyeDAO incluyeDAO;
    
    @Autowired
    private TeoriaManager teoriaManager;
    
    /**
     * Adds an inclusion relationship (padre -> hijo) and maintains the full
     * transitive closure of the theory hierarchy in the incluye table.
     * Rejects self-inclusions and cycles, and skips pairs that already exist.
     */
    @Override
    @Transactional
    public void addIncluye(Incluye incluye) {
        if (incluye == null || incluye.getPadre() == null || incluye.getHijo() == null) {
            throw new IllegalArgumentException("Both parent and child theories must be non-null");
        }
        Teoria padre = incluye.getPadre();
        Teoria hijo = incluye.getHijo();
        if (padre.getId() == hijo.getId()) {
            throw new IllegalArgumentException("A theory cannot include itself (id=" + padre.getId() + ")");
        }

        // Collect all ancestors of padre (including padre)
        Map<Integer, Teoria> ancestors = collectAncestors(padre);
        // Reject cycles: if hijo is already an ancestor of padre, adding padre -> hijo creates a cycle
        if (ancestors.containsKey(hijo.getId())) {
            throw new IllegalArgumentException(
                "Cyclic theory inclusion detected: theory " + hijo.getId() + " is already an ancestor of " + padre.getId());
        }

        // Collect all descendants of hijo (including hijo)
        Map<Integer, Teoria> descendants = collectDescendants(hijo);

        // Insert every missing pair in (ancestors x descendants)
        for (Teoria anc : ancestors.values()) {
            for (Teoria desc : descendants.values()) {
                if (anc.getId() == desc.getId()) {
                    continue;
                }
                if (incluyeDAO.getIncluye(anc, desc) == null) {
                    incluyeDAO.addIncluye(new Incluye(anc, desc));
                }
            }
        }
    }

    private Map<Integer, Teoria> collectAncestors(Teoria start) {
        Map<Integer, Teoria> visited = new LinkedHashMap<Integer, Teoria>();
        Deque<Teoria> queue = new ArrayDeque<Teoria>();
        visited.put(start.getId(), start);
        queue.add(start);

        while (!queue.isEmpty()) {
            Teoria current = queue.poll();
            List<Incluye> parents = incluyeDAO.geAlltIncluyeByHijo(current);
            if (parents != null) {
                for (Incluye inc : parents) {
                    Teoria p = inc.getPadre();
                    if (p != null && !visited.containsKey(p.getId())) {
                        visited.put(p.getId(), p);
                        queue.add(p);
                    }
                }
            }
        }
        return visited;
    }

    private Map<Integer, Teoria> collectDescendants(Teoria start) {
        Map<Integer, Teoria> visited = new LinkedHashMap<Integer, Teoria>();
        Deque<Teoria> queue = new ArrayDeque<Teoria>();
        visited.put(start.getId(), start);
        queue.add(start);

        while (!queue.isEmpty()) {
            Teoria current = queue.poll();
            List<Incluye> children = incluyeDAO.getAllIncluyeByPadre(current);
            if (children != null) {
                for (Incluye inc : children) {
                    Teoria c = inc.getHijo();
                    if (c != null && !visited.containsKey(c.getId())) {
                        visited.put(c.getId(), c);
                        queue.add(c);
                    }
                }
            }
        }
        return visited;
    }
    
    @Override
    @Transactional
    public void addIncluyeByChildTheory(Teoria childTheory, List<Integer> parentTheoryIds) {
        if (childTheory == null || parentTheoryIds == null || parentTheoryIds.isEmpty()) {
            return;
        }
        for (int i = 0; i < parentTheoryIds.size(); i++) {
            Integer parentId = parentTheoryIds.get(i);
            if (parentId == null) {
                continue;
            }
            Teoria parent = teoriaManager.getTeoria(parentId);
            if (parent == null) {
                throw new IllegalArgumentException("Parent theory with id " + parentId + " not found");
            }
            this.addIncluye(new Incluye(parent, childTheory));
        }
    }
    
    @Override
    @Transactional
    public void deleteIncluye(Incluye incluye) {
        incluyeDAO.deleteIncluye(incluye);
    }

    @Override
    @Transactional
    public Incluye getIncluye(Teoria padre, Teoria hijo) {
        return incluyeDAO.getIncluye(padre, hijo);
    }
    
    @Override
    @Transactional
    public List<Incluye> getAllIncluye() {
        return incluyeDAO.getAllIncluye();
    }
  
    @Override
    @Transactional
    public List<Incluye> getAllIncluyeByPadre(Teoria padre) {
        return incluyeDAO.getAllIncluyeByPadre(padre);
    }
    
    @Override
    @Transactional
    public List<Incluye> geAlltIncluyeByHijo(Teoria hijo) {
        return incluyeDAO.geAlltIncluyeByHijo(hijo);
    }
}
