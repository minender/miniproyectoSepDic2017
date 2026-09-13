package com.calclogic.lambdacalculo;

import com.calclogic.entity.Resuelve;
import com.calclogic.entity.Simbolo;
import com.calclogic.service.ResuelveManager;
import com.calclogic.service.SimboloManager;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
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

            System.out.println("Starting testTypedMAddition full 341 + 72...");
            Term additionTerm = ArithmeticUtilities.buildAddition("341", "72");
            TypedA typedA = new TypedA(additionTerm, "AdminTeoremas");
            TypedM typedM = new TypedM(9, 1, typedA, "", "AdminTeoremas");
            System.out.println("TypedM completed successfully!");
            System.out.println("Proof type: " + typedM.getProof().type());
            System.out.println("TypedM type: " + typedM.type());
            assertNotNull(typedM.getProof());

            com.calclogic.proof.StartingFromLeftMethodImpl method = new com.calclogic.proof.StartingFromLeftMethodImpl();
            method.setSimboloManager(sm);
            String historial = method.setBaseMethodProof("", "AdminTeoremas", typedM.getProof(), true, rm, null, sm);
            System.out.println("HISTORIAL RESULT:\n" + historial);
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
