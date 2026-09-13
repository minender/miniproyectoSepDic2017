package com.calclogic.lambdacalculo;

import com.calclogic.entity.Resuelve;
import com.calclogic.entity.Simbolo;
import com.calclogic.service.ResuelveManager;
import com.calclogic.service.SimboloManager;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import com.calclogic.parse.CombUtilities;
import junit.framework.TestCase;

public class TypedMTest extends TestCase {

    public void testTypedMAddition() {
        try {
            InvocationHandler handler = new InvocationHandler() {
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                    if (method.getName().equals("getResuelveByUserAndTeorema")) {
                        String teo = (String) args[1];
                        Resuelve r = new Resuelve();
                        if (teo.contains("c_{55}") && teo.contains("c_{57}") && teo.contains("c_{54}") && teo.contains("c_{43}")) {
                            r.setNumeroteorema("A.22");
                            r.setVariables(";b,a");
                            return r;
                        } else if (teo.equals("= (\\Phi_{bb} \\Phi_{b} c_{55}) (\\Phi_{cb} c_{55} \\Phi_{cb})")) {
                            r.setNumeroteorema("A.3");
                            r.setVariables(";a,b");
                            return r;
                        } else if (teo.contains("(\\Phi_{bb} (\\Phi_{bbb} \\Phi_{b} c_{55}) c_{55})")) {
                            r.setNumeroteorema("A.4");
                            r.setVariables(";c,b,a");
                            return r;
                        } else if (teo.contains("\\Phi_{cb} c_{42} c_{55}")) {
                            r.setNumeroteorema("A.1");
                            r.setVariables(";a");
                            return r;
                        } else if (teo.contains("\\Phi_{b} (c_{55} c_{42})")) {
                            r.setNumeroteorema("A.2");
                            r.setVariables(";a");
                            return r;
                        } else if (teo.contains("c_{57} \\Phi_{bcb} c_{55}) c_{57}")) {
                            r.setNumeroteorema("A.10");
                            r.setVariables(";c,a,b");
                            return r;
                        } else {
                            // Ground equations like digit additions have empty variables
                            r.setNumeroteorema("T.arith");
                            r.setVariables(";");
                            return r;
                        }
                    }
                    if (method.getName().equals("getSimbolo")) {
                        int index = (Integer) args[0];
                        String tipo = (index == 54 || index == 55 || index == 57) ? "t->t->t" : "t";
                        return new Simbolo("", false, 0, "", null, tipo);
                    }
                    if (method.getReturnType().equals(boolean.class)) return false;
                    if (method.getReturnType().equals(int.class)) return 0;
                    return null;
                }
            };
            ResuelveManager rm = (ResuelveManager) Proxy.newProxyInstance(
                ResuelveManager.class.getClassLoader(),
                new Class<?>[] { ResuelveManager.class },
                handler
            );
            SimboloManager sm = (SimboloManager) Proxy.newProxyInstance(
                SimboloManager.class.getClassLoader(),
                new Class<?>[] { SimboloManager.class },
                handler
            );
            TypedA.setResuelveManager(rm, sm);

            System.out.println("Starting testTypedMAddition full 200 + 72...");
            Term additionTerm = ArithmeticUtilities.buildAddition("200", "72");
            TypedA typedA = new TypedA(additionTerm, "AdminTeoremas");
            TypedM typedM = new TypedM(9, 1, typedA, "", "AdminTeoremas");
            System.out.println("200+72 TypedM completed successfully!");
            System.out.println("200+72 Proof type: " + typedM.getProof().type());
            Term reduced200 = ((App)((App)typedM.getProof().type()).p).q;
            System.out.println("200+72 Reduced term: " + reduced200);
            assertEquals("272", ArithmeticUtilities.termToNumber(reduced200));

            com.calclogic.proof.StartingFromLeftMethodImpl method = new com.calclogic.proof.StartingFromLeftMethodImpl();
            method.setSimboloManager(sm);
            String historial = method.setBaseMethodProof("", "AdminTeoremas", typedM.getProof(), true, rm, null, sm);
            System.out.println("HISTORIAL 200+72 RESULT:\n" + historial);
            assertNotNull(historial);

            // Test 341 + 72 -> 413
            Term add341_72 = ArithmeticUtilities.buildAddition("341", "72");
            TypedA a341 = new TypedA(add341_72, "AdminTeoremas");
            TypedM m341 = new TypedM(9, 1, a341, "", "AdminTeoremas");
            Term reduced341 = ((App)((App)m341.getProof().type()).p).q;
            System.out.println("341+72 reduced term: " + reduced341);
            assertEquals("413", ArithmeticUtilities.termToNumber(reduced341));

            // Test 13 + 24 -> 37
            Term add13_24 = ArithmeticUtilities.buildAddition("13", "24");
            TypedA a13 = new TypedA(add13_24, "AdminTeoremas");
            TypedM m13 = new TypedM(9, 1, a13, "", "AdminTeoremas");
            Term reduced13 = ((App)((App)m13.getProof().type()).p).q;
            System.out.println("13+24 reduced term: " + reduced13);
            assertEquals("37", ArithmeticUtilities.termToNumber(reduced13));

            // Test 2 + 4 (single digit without carry) -> 6
            Term add2_4 = ArithmeticUtilities.buildAddition("2", "4");
            TypedA a24 = new TypedA(add2_4, "AdminTeoremas");
            TypedM m24 = new TypedM(9, 1, a24, "", "AdminTeoremas");
            Term reduced24 = ((App)((App)m24.getProof().type()).p).q;
            System.out.println("2+4 reduced term: " + reduced24);
            assertEquals("6", ArithmeticUtilities.termToNumber(reduced24));

            // Test 7 + 5 (single digit with carry) -> 12
            Term add7_5 = ArithmeticUtilities.buildAddition("7", "5");
            TypedA a75 = new TypedA(add7_5, "AdminTeoremas");
            TypedM m75 = new TypedM(9, 1, a75, "", "AdminTeoremas");
            Term reduced75 = ((App)((App)m75.getProof().type()).p).q;
            System.out.println("7+5 reduced term: " + reduced75);
            assertEquals("12", ArithmeticUtilities.termToNumber(reduced75));
        } catch (Throwable t) {
            t.printStackTrace();
            fail("Exception thrown: " + t);
        }
    }

    public void testTypedMFallbackForNonAdminUser() {
        try {
            InvocationHandler handler = new InvocationHandler() {
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                    if (method.getName().equals("getResuelveByUserAndTeorema")) {
                        // Simulate theory restriction: user "admeneses" cannot see axioms through getResuelveByUserAndTeorema
                        return null;
                    }
                    if (method.getName().equals("getResuelveByTeorema")) {
                        String teo = (String) args[0];
                        Resuelve r = new Resuelve();
                        if (teo.contains("c_{55}") && teo.contains("c_{57}") && teo.contains("c_{54}") && teo.contains("c_{43}")) {
                            r.setNumeroteorema("A.22");
                            r.setVariables(";b,a");
                            return r;
                        } else if (teo.equals("= (\\Phi_{bb} \\Phi_{b} c_{55}) (\\Phi_{cb} c_{55} \\Phi_{cb})")) {
                            r.setNumeroteorema("A.3");
                            r.setVariables(";a,b");
                            return r;
                        } else if (teo.contains("(\\Phi_{bb} (\\Phi_{bbb} \\Phi_{b} c_{55}) c_{55})")) {
                            r.setNumeroteorema("A.4");
                            r.setVariables(";c,b,a");
                            return r;
                        } else if (teo.contains("\\Phi_{cb} c_{42} c_{55}")) {
                            r.setNumeroteorema("A.1");
                            r.setVariables(";a");
                            return r;
                        } else if (teo.contains("\\Phi_{b} (c_{55} c_{42})")) {
                            r.setNumeroteorema("A.2");
                            r.setVariables(";a");
                            return r;
                        } else if (teo.contains("c_{57} \\Phi_{bcb} c_{55}) c_{57}")) {
                            r.setNumeroteorema("A.10");
                            r.setVariables(";c,a,b");
                            return r;
                        } else {
                            r.setNumeroteorema("T.arith");
                            r.setVariables(";");
                            return r;
                        }
                    }
                    if (method.getName().equals("getSimbolo")) {
                        int index = (Integer) args[0];
                        String tipo = (index == 54 || index == 55 || index == 57) ? "t->t->t" : "t";
                        return new Simbolo("", false, 0, "", null, tipo);
                    }
                    if (method.getReturnType().equals(boolean.class)) return false;
                    if (method.getReturnType().equals(int.class)) return 0;
                    return null;
                }
            };
            ResuelveManager rm = (ResuelveManager) Proxy.newProxyInstance(
                ResuelveManager.class.getClassLoader(),
                new Class<?>[] { ResuelveManager.class },
                handler
            );
            SimboloManager sm = (SimboloManager) Proxy.newProxyInstance(
                SimboloManager.class.getClassLoader(),
                new Class<?>[] { SimboloManager.class },
                handler
            );
            TypedA.setResuelveManager(rm, sm);

            System.out.println("Starting testTypedMFallbackForNonAdminUser for admeneses...");
            Term additionTerm = ArithmeticUtilities.buildAddition("341", "72");
            TypedA typedA = new TypedA(additionTerm, "admeneses");
            TypedM typedM = new TypedM(9, 1, typedA, "", "admeneses");
            System.out.println("Fallback test completed successfully!");
            assertNotNull(typedM.getProof());
        } catch (Throwable t) {
            t.printStackTrace();
            fail("Exception thrown in fallback test: " + t);
        }
    }
}
