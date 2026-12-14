<!-- Modal -->
<div class="modal fade" id="confirmationModal" tabindex="-1" role="dialog" aria-labelledby="exampleModalLabel" aria-hidden="true">
    <div class="modal-dialog" role="document">
        <div class="modal-content" style="width: 450px;">
            <div class="modal-header" id="modal-header">
                <!-- Place holder for header -->
            </div>
            <div class="modal-body" id="modal-body">  
                <!-- Placeholder for message -->
            </div>
            <div class="modal-footer d-flex justify-content-center">
                <!-- ACCEPT/CANCEL BUTTONS -->
                <div class="container-fluid" id='accept-cancel-buttons'>
                    <div class="row d-flex justify-content-center" style="margin-left: 0 !important;">
                        <div class="col-md-6 d-flex justify-content-center">
                            <!-- cancels the confirmation -->
                            <button type="button" class="btn btn-danger" style="width: 100px !important;" onclick="closeModal()">
                                Cancel
                            </button>
                        </div>
                        <div class="col-md-6 d-flex justify-content-center">
                            <!-- accepts the confirmation -->
                            <button type="button" class="btn btn-success" style="width: 100px !important;" onclick="accept()">
                                Accept
                            </button>
                        </div>
                    </div>
                </div>
                <!-- INPUT BLOCK -->
                <div class="container-fluid" id='input_cases'>
                    <input name="nCases" id="nCases_id" value=""/>
                </div>
                <!-- OK BUTTONS BLOCK -->
                <div class="container-fluid" id='ok-buttons'>
                    <div class="row d-none d-flex justify-content-center">
                        <div class="col-md-6 d-flex justify-content-center">
                            <!-- closes the modal -->
                            <button type="button" class="btn btn-default" style="width: 100px !important;" onclick="okButton()">
                                OK
                            </button>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>
        
<!-- Modal Trigger Function -->
<script type="text/javascript">
    function openModalWithConfirmation(message) {
        document.getElementById('modal-body').innerHTML = message;
        switchToOkButtons();
        $('#confirmationModal').modal('show');
    }
    
    var selectedMethod = null; // Currently selected proof method.

    // Lets the current method be shown as a whole phrase to the user
    var methodPhrase = {
        DS: "Direct",
        SL: "Starting from one side",
        WL: "Weakening",
        WR: "Strengthening",
        ND: "Natural Deduction",
        DE: "Deduction (Assume the Antecedent)",
        TL: "Transitivity",
        CO: "Contradiction",
        CR: "Counter-reciprocal",
        MP: "Modus ponens",
        EL: "Equanimity",
        AI: "Proof by parts",
        MI: "Mutual implication",
        CA: "Case analysis",
        WI: "Witness",
    };

    /*
        Opens the modal to get some confirmation from user depending on the 
        proof method selected.
        methodId: id of the proof method selected
    */
    function openModal(methodId) {
        let commonPrefix = "Are you sure you want to use the";
        let commonSufix = "Method?";
        let type = methodPhrase[methodId];

        // pick method to take actions correspondingly
        this.selectedMethod = methodId;
        $('#ok-buttons').addClass('d-none');
        $('#input_cases').addClass('d-none');
        $('#accept-cancel-buttons').removeClass('d-none');

        // build the message for the confirmation
        let message = commonPrefix + " " + type + " " + commonSufix;

        // insert the message and show the modal
        document.getElementById('modal-header').innerHTML = 'Confirmation';
        document.getElementById('modal-body').innerHTML = message;
        $('#confirmationModal').modal('show');
    }

    /*
        Sets the body of the modal with the message provided.
        text: string to be added to the body
    */
    function setModalBody(text) {
        document.getElementById('modal-body').innerHTML = text;
    }

    /*
        Hide accept/cancel buttons block and shows the ok buttons block
        to alternate between confirmation and just information modal.
    */
    function switchToOkButtons() {
        document.getElementById('modal-header').innerHTML = 'Information';
        $('#ok-buttons').removeClass('d-none');
        $('#accept-cancel-buttons').addClass('d-none');
    }

    /*
        Accepts the confirmation prompted to the user, takes an action depending
        on the proof method previously selected.
    */
    async function accept() {
        if (buttonsEnabled){
            buttonsEnabled = false;

            $("#selectTeoInicial").val("0");
            let message = null;
            let method = this.selectedMethod;

            switch (method){
                case "DS": // Direct method
                    $("#selectTeoInicial").val("1");

                    // This is what makes the theorem be clickable
                    $(".teoIdName").css({"cursor":"pointer","color":"#08c"});
                    $(".operator").css({"cursor":"","color":""});

                    message = 'Please, select the theorem with which the proof will begin.';

                    // If the AJAX is called from here, we must put the current expression as clickable.
                    // The other case will be called from the view "infer.jsp"
                    method = "DS Clickable"; 
                    break;

                case "SL": // One-sided method
                    message = 'Please, select the side from which the proof will begin.';

                    // If the AJAX is called from here, we must put the current expression as clickable.
                    // The other case will be called from the view "infer.jsp"
                    method = "SL Clickable"; 
                    break;

                case "CA": // Proof by cases method
                    message = 'Please, enter the number of cases that will be proved.';
                    $('#input_cases').removeClass('d-none');
                    break;

                case "AI": // And introduction method
                    break;
                case "MI": // Mutual implication method
                    message = "Please, select a proof method for the case.";
                    break;

                case "CO": // Contradiction method
                    break;
                case "CR": // Counter-reciprocal method
                    message = "Please, select another method to do the sub-proof.";
                    break;
                case "DE": // Deduction (Assume the Antecedent) method
                    message = "Please, select another method to do the sub-proof.";
                    break;
                case "MP": // Counter-reciprocal method
                    $("#selectTeoInicial").val("2");
                    $(".teoIdName").css({"cursor":"pointer","color":"#08c"});
                    $(".operator").css({"cursor":"","color":""});
                    message = 'Please, select the implication with which modus ponens will be used.';

                    // If the AJAX is called from here, we must put the current expression as clickable.
                    // The other case will be called from the view "infer.jsp"
                    method = "MP Clickable";
                    break;
                case "EL": // Counter-reciprocal method
                    $("#selectTeoInicial").val("3");
                    $(".teoIdName").css({"cursor":"pointer","color":"#08c"});
                    $(".operator").css({"cursor":"","color":""});
                    message = 'Please, select the equivalence with which equanimity will be used.';

                    // If the AJAX is called from here, we must put the current expression as clickable.
                    // The other case will be called from the view "infer.jsp"
                    method = "EL Clickable";
                    break;
                case "ER": // Counter-reciprocal method
                    $("#selectTeoInicial").val("4");
                    $(".teoIdName").css({"cursor":"pointer","color":"#08c"});
                    $(".operator").css({"cursor":"","color":""});
                    message = 'Please, select the equivalence with which equanimity will be used.';

                    // If the AJAX is called from here, we must put the current expression as clickable.
                    // The other case will be called from the view "infer.jsp"
                    method = "ER Clickable";
                    break;
                case "WL": // Weakening method
                    break;
                case "WR": // Strengthening method
                    break;
                case "TL": // Transitivity method
                    message = 'Please, select the side from which the proof will begin.';
                    // If the AJAX is called from here, we must put the current expression as clickable.
                    // The other case will be called from the view "infer.jsp"
                    method = "TL Clickable"; 
                    break;
                default:
                    break;
            }

            if (method === 'CA') {
                setModalBody(message);
                switchToOkButtons();
            }
            else {
              let success = await proofMethodAjax(method);

              if (success && (message!=null)){ // Case in which we must put a message
                await setModalBody(message);
                switchToOkButtons();
              }
              else {
                closeModal();
              }
            }
        }
    }

    // Hides the modal 
    function closeModal() {
        $('#confirmationModal').modal('hide');
        buttonsEnabled = true;
    }

    // Closes modal and adds formula inputs for proof by cases
    function okButton() {
        if(this.selectedMethod === "CA"){
           var input = $('#nCases_id');
           var nCases = parseInt(input.val());
           input.val('');
           if (!isNaN(nCases) && nCases >= 1) {
             $('#metodosDiv').hide();
             $('#inferForm').show();
             //$('#jaxButtonsDiv').show();
             //$("#stSustLeibDiv").show();//.removeClass('d-none');
             $("#statementDiv").hide();
             $("#leibnizDiv").hide();
             $("#BtnInferir").val('Ok');
             $("#BtnLimpiar").hide();
             var casesList = '1';
             for (let i=2; i<=nCases; i++) {
                 casesList += ','+i; 
             }
             setJaxSubstitutionVariables(casesList,'substitutionButtonsId');
             $('#input_cases').addClass('d-none');
             window['caseAnalysis'] = 1;
             closeModal();
           }
           else
             alert("The number of cases must be a positive number");
        }
        else
          closeModal();
    }
</script>