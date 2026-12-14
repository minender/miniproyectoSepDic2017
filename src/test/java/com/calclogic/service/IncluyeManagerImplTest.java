package com.calclogic.service;

import com.calclogic.dao.IncluyeDAO;
import com.calclogic.entity.Incluye;
import com.calclogic.entity.Teoria;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import junit.framework.TestCase;

/**
 * Unit tests for hierarchical theory inclusion (full transitive closure) in IncluyeManagerImpl.
 */
public class IncluyeManagerImplTest extends TestCase {

    private IncluyeManagerImpl manager;
    private InMemoryIncluyeDAO dao;
    private Map<Integer, Teoria> theories;

    private static class InMemoryIncluyeDAO implements IncluyeDAO {
        final List<Incluye> rows = new ArrayList<Incluye>();

        @Override
        public void addIncluye(Incluye incluye) {
            if (getIncluye(incluye.getPadre(), incluye.getHijo()) != null) {
                throw new IllegalStateException("Duplicate primary key ("
                    + incluye.getPadre().getId() + ", " + incluye.getHijo().getId() + ")");
            }
            rows.add(incluye);
        }

        @Override
        public void deleteIncluye(Incluye incluye) {
            rows.remove(incluye);
        }

        @Override
        public Incluye getIncluye(Teoria padre, Teoria hijo) {
            for (Incluye inc : rows) {
                if (inc.getPadre().getId() == padre.getId() && inc.getHijo().getId() == hijo.getId()) {
                    return inc;
                }
            }
            return null;
        }

        @Override
        public List<Incluye> getAllIncluye() {
            return new ArrayList<Incluye>(rows);
        }

        @Override
        public List<Incluye> getAllIncluyeByPadre(Teoria padre) {
            List<Incluye> res = new ArrayList<Incluye>();
            for (Incluye inc : rows) {
                if (inc.getPadre().getId() == padre.getId()) {
                    res.add(inc);
                }
            }
            return res;
        }

        @Override
        public List<Incluye> geAlltIncluyeByHijo(Teoria hijo) {
            List<Incluye> res = new ArrayList<Incluye>();
            for (Incluye inc : rows) {
                if (inc.getHijo().getId() == hijo.getId()) {
                    res.add(inc);
                }
            }
            return res;
        }

        Set<String> pairs() {
            Set<String> set = new HashSet<String>();
            for (Incluye inc : rows) {
                set.add(inc.getPadre().getId() + "->" + inc.getHijo().getId());
            }
            return set;
        }
    }

    private Teoria makeTheory(int id, String name) {
        Teoria t = new Teoria(name);
        t.setId(id);
        theories.put(id, t);
        return t;
    }

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        dao = new InMemoryIncluyeDAO();
        theories = new HashMap<Integer, Teoria>();
        manager = new IncluyeManagerImpl();

        Field daoField = IncluyeManagerImpl.class.getDeclaredField("incluyeDAO");
        daoField.setAccessible(true);
        daoField.set(manager, dao);

        TeoriaManager stubTm = new TeoriaManager() {
            @Override public Teoria addTeoria(Teoria teoria) { theories.put(teoria.getId(), teoria); return teoria; }
            @Override public void updateTeoria(Teoria teoria) { theories.put(teoria.getId(), teoria); }
            @Override public void deleteTeoria(int id) { theories.remove(id); }
            @Override public Teoria getTeoria(int id) { return theories.get(id); }
            @Override public List<Teoria> getAllTeoria() { return new ArrayList<Teoria>(theories.values()); }
        };
        Field tmField = IncluyeManagerImpl.class.getDeclaredField("teoriaManager");
        tmField.setAccessible(true);
        tmField.set(manager, stubTm);
    }

    public void testMultiLevelChainGroupsRingsFields() {
        Teoria pred = makeTheory(1, "Predicate Logic");
        Teoria groups = makeTheory(2, "Groups");
        Teoria rings = makeTheory(3, "Rings");
        Teoria fields = makeTheory(4, "Fields");

        manager.addIncluyeByChildTheory(groups, Collections.singletonList(pred.getId()));
        manager.addIncluyeByChildTheory(rings, Collections.singletonList(groups.getId()));
        manager.addIncluyeByChildTheory(fields, Collections.singletonList(rings.getId()));

        Set<String> expected = new HashSet<String>(Arrays.asList(
            "1->2",
            "1->3", "2->3",
            "1->4", "2->4", "3->4"
        ));
        assertEquals(6, dao.rows.size());
        assertEquals(expected, dao.pairs());
    }

    public void testDiamondHierarchyDeduplicatesSharedAncestors() {
        Teoria a = makeTheory(1, "Logic");
        Teoria b = makeTheory(2, "Order");
        Teoria c = makeTheory(3, "Algebra");
        Teoria d = makeTheory(4, "OrderedFields");

        manager.addIncluyeByChildTheory(b, Collections.singletonList(a.getId()));
        manager.addIncluyeByChildTheory(c, Collections.singletonList(a.getId()));
        manager.addIncluyeByChildTheory(d, Arrays.asList(b.getId(), c.getId()));

        Set<String> expected = new HashSet<String>(Arrays.asList(
            "1->2", "1->3",
            "1->4", "2->4", "3->4"
        ));
        assertEquals(5, dao.rows.size());
        assertEquals(expected, dao.pairs());
    }

    public void testAddingParentToExistingSubtreePropagatesToDescendants() {
        Teoria sets = makeTheory(1, "Sets");
        Teoria groups = makeTheory(2, "Groups");
        Teoria rings = makeTheory(3, "Rings");
        Teoria fields = makeTheory(4, "Fields");

        // Build Groups -> Rings -> Fields first
        manager.addIncluye(new Incluye(groups, rings));
        manager.addIncluye(new Incluye(rings, fields));

        // Later connect Sets -> Groups; must propagate Sets -> Rings and Sets -> Fields
        manager.addIncluye(new Incluye(sets, groups));

        Set<String> expected = new HashSet<String>(Arrays.asList(
            "2->3", "2->4", "3->4",
            "1->2", "1->3", "1->4"
        ));
        assertEquals(6, dao.rows.size());
        assertEquals(expected, dao.pairs());
    }

    public void testSelfInclusionAndCyclesAreRejected() {
        Teoria a = makeTheory(1, "A");
        Teoria b = makeTheory(2, "B");
        Teoria c = makeTheory(3, "C");

        try {
            manager.addIncluye(new Incluye(a, a));
            fail("Self-inclusion must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }

        manager.addIncluye(new Incluye(a, b));
        manager.addIncluye(new Incluye(b, c));
        int countBefore = dao.rows.size();

        try {
            manager.addIncluye(new Incluye(c, a));
            fail("Cyclic inclusion C -> A must throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        assertEquals("Graph must remain unchanged after rejected cycle", countBefore, dao.rows.size());
    }

    public void testIdempotentReinsertion() {
        Teoria a = makeTheory(1, "A");
        Teoria b = makeTheory(2, "B");

        manager.addIncluye(new Incluye(a, b));
        manager.addIncluye(new Incluye(a, b));
        assertEquals(1, dao.rows.size());
    }
}
