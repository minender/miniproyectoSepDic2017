<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="sf" uri="http://www.springframework.org/tags/form" %>
<%@ taglib uri="http://tiles.apache.org/tags-tiles" prefix="tiles" %>
<!DOCTYPE html>
<html>
    <tiles:insertDefinition name="header" />
    <style>
        .addition-card {
            background: #ffffff;
            border-radius: 8px;
            box-shadow: 0 4px 12px rgba(0,0,0,0.08);
            padding: 25px;
            margin-top: 25px;
            margin-bottom: 25px;
        }
        .proof-display-card {
            background: #ffffff;
            border-radius: 8px;
            border-left: 5px solid #28a745;
            box-shadow: 0 4px 16px rgba(0,0,0,0.1);
            padding: 30px;
            margin-top: 20px;
            margin-bottom: 30px;
            font-size: 1.15rem;
            line-height: 1.8;
            overflow-x: auto;
        }
        .input-number {
            font-size: 1.25rem;
            font-weight: 600;
            text-align: center;
            letter-spacing: 2px;
        }
        .operator-plus {
            font-size: 2rem;
            font-weight: bold;
            color: #0056b3;
            display: flex;
            align-items: center;
            justify-content: center;
        }
        .loading-spinner {
            display: none;
            text-align: center;
            padding: 20px;
        }
    </style>
    <body>
        <tiles:insertDefinition name="nav" />

        <div class="container" style="max-width: 950px; margin-top: 30px;">
            <div class="row">
                <div class="col-12">
                    <h2 class="text-primary font-weight-bold">
                        <i class="fa fa-calculator" aria-hidden="true"></i> Suma Simb&oacute;lica Automatizada
                    </h2>
                </div>
            </div>

            <!-- Form Card -->
            <div class="addition-card">
                <form id="sumaForm" action="${pageContext.request.contextPath}/eval/${usuario.login}/sumaSimbolica" method="POST">
                    <div class="row align-items-center">
                        <div class="col-md-5">
                            <label for="sumando1" class="form-label font-weight-bold">Primer Sumando</label>
                            <input type="text" id="sumando1" name="sumando1" class="form-control form-control-lg input-number" 
                                   value="${sumaSimbolicaForm.sumando1}" placeholder="Ej. 341" required pattern="\d+" />
                        </div>
                        <div class="col-md-2 text-center operator-plus">
                            $+$
                        </div>
                        <div class="col-md-5">
                            <label for="sumando2" class="form-label font-weight-bold">Segundo Sumando</label>
                            <input type="text" id="sumando2" name="sumando2" class="form-control form-control-lg input-number" 
                                   value="${sumaSimbolicaForm.sumando2}" placeholder="Ej. 72" required pattern="\d+" />
                        </div>
                    </div>

                    <div class="row mt-4">
                        <div class="col-12 text-right">
                            <button type="submit" id="btnSubmit" class="btn btn-success btn-lg px-4 font-weight-bold">
                                <i class="fa fa-cogs" aria-hidden="true"></i> Generar Demostraci&oacute;n
                            </button>
                        </div>
                    </div>
                </form>
            </div>

            <!-- Loading indicator -->
            <div id="loading" class="loading-spinner">
                <div class="spinner-border text-primary" role="status">
                    <span class="sr-only">Calculando deducci&oacute;n formal...</span>
                </div>
                <p class="mt-2 text-muted">Sintetizando &aacute;rbol de inferencias formales y renderizando $\LaTeX$...</p>
            </div>

            <!-- Error message if any -->
            <c:if test="${not empty errorMsg}">
                <div class="alert alert-danger alert-dismissible fade show" role="alert">
                    <strong>Error:</strong> ${errorMsg}
                    <button type="button" class="close" data-dismiss="alert" aria-label="Close">
                        <span aria-hidden="true">&times;</span>
                    </button>
                </div>
            </c:if>

            <!-- Proof Display Section -->
            <div id="proofContainerWrapper" style="${hasResult ? '' : 'display:none;'}">
                <div class="d-flex justify-content-between align-items-center mb-2">
                    <h4 class="text-success font-weight-bold mb-0">
                        <i class="fa fa-check-circle" aria-hidden="true"></i> Demostraci&oacute;n Formal Generada
                    </h4>
                </div>
                <div class="proof-display-card" id="proofDisplayCard">
                    <div id="proofContent">
                        ${historial}
                    </div>
                </div>
            </div>

        </div>

        <tiles:insertDefinition name="footer" />

        <script type="text/javascript">
            // AJAX Submission handler for seamless interaction without full reload
            $(document).ready(function() {
                $('#sumaForm').on('submit', function(e) {
                    var s1 = $('#sumando1').val().trim();
                    var s2 = $('#sumando2').val().trim();

                    if (!/^\d+$/.test(s1) || !/^\d+$/.test(s2)) {
                        alert("Por favor introduzca números enteros válidos.");
                        e.preventDefault();
                        return;
                    }

                    // Show loading
                    $('#loading').show();
                    $('#btnSubmit').prop('disabled', true);

                    // If browser supports fetch/ajax, use Ajax endpoint:
                    $.ajax({
                        url: '${pageContext.request.contextPath}/eval/${usuario.login}/sumaSimbolicaAjax',
                        type: 'POST',
                        data: {
                            sumando1: s1,
                            sumando2: s2
                        },
                        success: function(response) {
                            $('#loading').hide();
                            $('#btnSubmit').prop('disabled', false);

                            if (response.error && response.error.length > 0) {
                                alert("Error generando demostración: " + response.error);
                                return;
                            }

                            if (response.historial && response.historial.length > 0) {
                                $('#proofContent').html(response.historial);
                                $('#proofContainerWrapper').show();

                                // Tell MathJax to re-render the mathematical equations
                                if (window.MathJax && MathJax.Hub) {
                                    MathJax.Hub.Queue(["Typeset", MathJax.Hub, "proofContent"]);
                                }
                            }
                        },
                        error: function(xhr, status, error) {
                            $('#loading').hide();
                            $('#btnSubmit').prop('disabled', false);
                            // Fallback to regular form submission if AJAX fails
                            $('#sumaForm').off('submit').submit();
                        }
                    });

                    e.preventDefault();
                });
            });
        </script>
    </body>
</html>
