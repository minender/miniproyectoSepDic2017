// Used by "misTeoremas.jsp"
function buscarSoluciones(idTeo){
    var url = window.location.href + "/listaSolucion";
    var data = {};
    data["teoid"] = idTeo;
    $("#loadingModal").css('display','inline-block');
    $.ajax({
        type:'POST',
        url: url,
        dataType:'json',
        data:data,
        success: function(data){
            $("#loadingModal").css('display','none');
            var i = 0;
            $('#listaSoluciones').html("");
            var len = Object.keys(data.soluciones).length;
            var i;
            for (i=1; i <= len; i++){
                var key = "Proof "+i;//(len-i+1);
                if (data.soluciones[key] == undefined)
                    key = "(Incomplete) Proof "+i;
                var link = "<a href='javascript:buscarFormula("+ data.soluciones[key] +","+ data.idTeo +");'> ";
                link = link + key + "</a>";//"Proof " + i + "</a>";
                var basurita = "<a onclick=\"return confirm('Are you sure you want to delete the proof?')\" href='javascript:delSol(" + data.soluciones[key] + ");'><i class=\"fa fa-trash\"></i></a>";
                link = link + " " + basurita;
                $('#listaSoluciones').append("<li>" + link + " </li>");

            }
            if(len != 0){
                $("#panelSoluciones").removeClass("d-none");
                $('#formula').html("");
            }
            else{
                alert("The selected theorem has no saved proofs.");
                $("#panelSoluciones").removeClass("d-none");
            }
        }  
    });
}

// Used by "misTeoremas.jsp"
function buscarMetaSoluciones(idTeo){
    $('#listaSoluciones').html("");
    var link = "<a href='javascript:buscarMetaFormula("+idTeo+");'> ";
    link = link + "Proof 1" + "</a>";
    $('#listaSoluciones').append("<li>" + link +  " </li>");
    $("#panelSoluciones").removeClass("d-none");
    $('#formula').html("");
}

function buscarFormula(idSol,idTeo){
    
    var data = {};
    var url = window.location.href + "/buscarFormula";
    data["idSol"] = idSol;
    data["idTeo"] = idTeo;
    $("#loadingModal").css('display','inline-block');
    $.ajax({
        type:'POST',
        url: url,
        dataType:'json',
        data:data,
        success: function(data){
            $("#loadingModal").css('display','none');
            $('#formula').html(data.historial);
            MathJax.Hub.Typeset();
        }
        
    });
}

function buscarMetaFormula(idTeo){
    var data = {};
    var url = window.location.href + "/buscarMetaFormula";
    data["idTeo"] = idTeo;
    $("#loadingModal").css('display','inline-block');
    $.ajax({
        type:'POST',
        url: url,
        dataType:'json',
        data:data,
        success: function(data){
            $("#loadingModal").css('display','none');
            $('#formula').html(data.historial);
            MathJax.Hub.Typeset();
        }
    });
}

function buscarAnalogias(idTeo){
    var data = {};
    var url = window.location.href + "/buscarAnalogias";
    data["idTeo"] = idTeo;
    $("#loadingModal").css('display','inline-block');
    $.ajax({
        type:'POST',
        url: url,
        dataType:'json',
        data:data,
        success: function(data){
            $("#loadingModal").css('display','none');
            $("#panelSoluciones").addClass("d-none");
            $('#formula').html(data.historial);
            MathJax.Hub.Typeset();
        },
        error: function(){
            $("#loadingModal").css('display','none');
            $('#formula').html("<div class='alert alert-danger'>Error searching analogies.</div>");
        }
    });
}

function importAnalogy(idTeo, analogyIndex){
    var numero = $("#analogyNum_" + analogyIndex).val();
    var nombre = $("#analogyName_" + analogyIndex).val();
    var url = window.location.href + "/importAnalogy";
    $("#loadingModal").css('display','inline-block');
    $.ajax({
        type:'POST',
        url: url,
        dataType:'json',
        data: {
            idTeo: idTeo,
            analogyIndex: analogyIndex,
            numero: numero,
            nombre: nombre
        },
        success: function(data){
            $("#loadingModal").css('display','none');
            if (data.success) {
                alert(data.message);
                location.reload();
            } else {
                alert("Error: " + data.message);
            }
        },
        error: function(){
            $("#loadingModal").css('display','none');
            alert("Error importing analogous theorem.");
        }
    });
}

function proveByAnalogy(idTeo){
    var url = window.location.href + "/proveByAnalogy";
    $("#loadingModal").css('display','inline-block');
    $.ajax({
        type:'POST',
        url: url,
        dataType:'json',
        data: { idTeo: idTeo },
        success: function(data){
            $("#loadingModal").css('display','none');
            $("#panelSoluciones").addClass("d-none");
            $('#formula').html(data.historial);
            MathJax.Hub.Typeset();
        },
        error: function(){
            $("#loadingModal").css('display','none');
            $('#formula').html("<div class='alert alert-danger'>Error searching proof by analogy.</div>");
        }
    });
}

function saveAnalogyProof(goalTeoId, srcTeoId, analogyIndex){
    var url = window.location.href + "/saveAnalogyProof";
    $("#loadingModal").css('display','inline-block');
    $.ajax({
        type:'POST',
        url: url,
        dataType:'json',
        data: {
            goalTeoId: goalTeoId,
            srcTeoId: srcTeoId,
            analogyIndex: analogyIndex
        },
        success: function(data){
            $("#loadingModal").css('display','none');
            if (data.success) {
                alert(data.message);
                location.reload();
            } else {
                alert("Error: " + data.message);
            }
        },
        error: function(){
            $("#loadingModal").css('display','none');
            alert("Error saving proof by analogy.");
        }
    });
}

function delSol(idSol){
    
    var data = {};
    var url = window.location.href + "/deleteSol/" + idSol;
    $("#loadingModal").css('display','inline-block');
    $.ajax({
        type:'POST',
        url: url,
        data:data,
        success: function(data){
            $("#loadingModal").css('display','none');
            alert(data);
            location.reload();
            //MathJax.Hub.Typeset();
        }
    });
}

function delTeo(idTeo){
    
    var data = {};
    var url = window.location.href + "/deleteTeo/" + idTeo;
    console.log(url);
    $("#loadingModal").css('display','inline-block');
    $.ajax({
        type:'POST',
        url: url,
        data:data,
        success: function(data){
            $("#loadingModal").css('display','none');
            alert(data);
            location.reload();
            //MathJax.Hub.Typeset();
        }
    });
}