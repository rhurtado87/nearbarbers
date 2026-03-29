package com.nearbarbers.app.core.localization

import com.nearbarbers.app.domain.language.AppLanguage

object AppStrings {
    
    fun getStrings(language: AppLanguage): LocalizedStrings {
        return when (language) {
            AppLanguage.ENGLISH -> EnglishStrings()
            AppLanguage.SPANISH -> SpanishStrings()
            AppLanguage.FRENCH -> FrenchStrings()
            AppLanguage.GERMAN -> GermanStrings()
            AppLanguage.PORTUGUESE -> PortugueseStrings()
            AppLanguage.HINDI -> HindiStrings()
        }
    }
}

interface LocalizedStrings {
    // Common
    val welcomeMessage: String
    val loading: String
    val error: String
    val success: String
    val retry: String
    val cancel: String
    val ok: String
    val save: String
    val delete: String
    val edit: String
    
    // Authentication
    val loginTitle: String
    val email: String
    val password: String
    val loginButton: String
    val loginError: String
    val emailEmpty: String
    val passwordEmpty: String
    val invalidEmail: String
    val createAccount: String
    val confirmPassword: String
    val signUpButton: String
    val dontHaveAccount: String
    val alreadyHaveAccount: String
    val passwordsDontMatch: String
    val passwordTooShort: String
    
    // Barber Booking
    val selectBarber: String
    val barberName: String
    val specialty: String
    val rating: String
    val availableSlots: String
    val selectService: String
    val bookAppointment: String
    val proceedToPayment: String
    
    // Booking Details
    val date: String
    val time: String
    val service: String
    val selectDateTime: String
    val selectDate: String
    val selectTime: String
    
    // Tip & Payment
    val tipPercentage: String
    val tip: String
    val serviceAmount: String
    val totalAmount: String
    val payNow: String
    val payment: String
    val paymentFailed: String
    val paymentSuccess: String
    val transactionId: String
    val retryPayment: String
    
    // Confirmation
    val bookingConfirmed: String
    val bookingConfirmationMessage: String
    val whatsNext: String
    val checkEmail: String
    val setReminder: String
    val arriveEarly: String
    val bookAnother: String
    
    // Settings & Language
    val settings: String
    val language: String
    val changeLanguage: String
    val selectLanguage: String
    val languageChanged: String
    val preferences: String
    val account: String
    val profile: String
    val notifications: String
    val about: String
    val logout: String
    
    // Error Messages
    val networkError: String
    val unexpectedError: String
    val fieldRequired: String
    val pleaseCompleteAllFields: String
    val barberNotSelected: String
    val serviceNotSelected: String
    
    // Payment Details
    val processingPayment: String
    val orderSummary: String
    val transactionDetails: String
    val continueButton: String
    val paymentErrorMessage: String
    val noBarbersAvailable: String
}

class EnglishStrings : LocalizedStrings {
    override val welcomeMessage = "Welcome to NearBarbers"
    override val loading = "Loading..."
    override val error = "Error"
    override val success = "Success"
    override val retry = "Retry"
    override val cancel = "Cancel"
    override val ok = "OK"
    override val save = "Save"
    override val delete = "Delete"
    override val edit = "Edit"
    
    override val loginTitle = "Welcome to NearBarbers"
    override val email = "Email"
    override val password = "Password"
    override val loginButton = "Log in"
    override val loginError = "Login failed. Please try again."
    override val emailEmpty = "Email cannot be empty"
    override val passwordEmpty = "Password cannot be empty"
    override val invalidEmail = "Please enter a valid email"
    override val createAccount = "Create Account"
    override val confirmPassword = "Confirm Password"
    override val signUpButton = "Sign Up"
    override val dontHaveAccount = "Don't have an account? Sign up"
    override val alreadyHaveAccount = "Already have an account? Log in"
    override val passwordsDontMatch = "Passwords don't match"
    override val passwordTooShort = "Password must be at least 6 characters"
    
    override val selectBarber = "Select a Barber"
    override val barberName = "Barber Name"
    override val specialty = "Specialty"
    override val rating = "Rating"
    override val availableSlots = "Available slots"
    override val selectService = "Select Service"
    override val bookAppointment = "Book Appointment"
    override val proceedToPayment = "Proceed to Payment"
    
    override val date = "Date"
    override val time = "Time"
    override val service = "Service"
    override val selectDateTime = "Select Date & Time"
    override val selectDate = "Select Date"
    override val selectTime = "Select Time"
    
    override val tipPercentage = "Tip Percentage"
    override val tip = "Tip"
    override val serviceAmount = "Service Amount"
    override val totalAmount = "Total Amount"
    override val payNow = "Pay Now"
    override val payment = "Payment"
    override val paymentFailed = "Payment Failed"
    override val paymentSuccess = "Payment Successful"
    override val transactionId = "Transaction ID"
    override val retryPayment = "Retry Payment"
    
    override val bookingConfirmed = "Booking Confirmed!"
    override val bookingConfirmationMessage = "Your appointment has been successfully booked. You will receive a confirmation email shortly."
    override val whatsNext = "What's Next?"
    override val checkEmail = "Check Your Email - A confirmation has been sent with all booking details"
    override val setReminder = "Set Reminder - Mark your calendar for the appointment date and time"
    override val arriveEarly = "Arrive Early - Please arrive 5-10 minutes before your appointment"
    override val bookAnother = "Book Another Appointment"
    
    override val settings = "Settings"
    override val language = "Language"
    override val changeLanguage = "Change Language"
    override val selectLanguage = "Select Language"
    override val languageChanged = "Language changed successfully"
    override val preferences = "Preferences"
    override val account = "Account"
    override val profile = "Profile"
    override val notifications = "Notifications"
    override val about = "About"
    override val logout = "Log Out"
    
    override val networkError = "Network error. Please check your connection."
    override val unexpectedError = "An unexpected error occurred"
    override val fieldRequired = "This field is required"
    override val pleaseCompleteAllFields = "Please complete all required fields"
    override val barberNotSelected = "Please select a barber"
    override val serviceNotSelected = "Please select a service"
    
    override val processingPayment = "Processing Payment..."
    override val orderSummary = "Order Summary"
    override val transactionDetails = "Transaction Details"
    override val continueButton = "Continue"
    override val paymentErrorMessage = "An error occurred during payment. Please try again."
    override val noBarbersAvailable = "No barbers available"
}

class SpanishStrings : LocalizedStrings {
    override val welcomeMessage = "Bienvenido a NearBarbers"
    override val loading = "Cargando..."
    override val error = "Error"
    override val success = "Éxito"
    override val retry = "Reintentar"
    override val cancel = "Cancelar"
    override val ok = "OK"
    override val save = "Guardar"
    override val delete = "Eliminar"
    override val edit = "Editar"
    
    override val loginTitle = "Bienvenido a NearBarbers"
    override val email = "Correo Electrónico"
    override val password = "Contraseña"
    override val loginButton = "Iniciar Sesión"
    override val loginError = "El inicio de sesión falló. Intente de nuevo."
    override val emailEmpty = "El correo electrónico no puede estar vacío"
    override val passwordEmpty = "La contraseña no puede estar vacía"
    override val invalidEmail = "Por favor, ingrese un correo electrónico válido"
    override val createAccount = "Crear cuenta"
    override val confirmPassword = "Confirmar contraseña"
    override val signUpButton = "Registrarse"
    override val dontHaveAccount = "¿No tienes cuenta? Regístrate"
    override val alreadyHaveAccount = "¿Ya tienes cuenta? Iniciar sesión"
    override val passwordsDontMatch = "Las contraseñas no coinciden"
    override val passwordTooShort = "La contraseña debe tener al menos 6 caracteres"
    
    override val selectBarber = "Seleccionar un Barbero"
    override val barberName = "Nombre del Barbero"
    override val specialty = "Especialidad"
    override val rating = "Calificación"
    override val availableSlots = "Espacios disponibles"
    override val selectService = "Seleccionar Servicio"
    override val bookAppointment = "Reservar Cita"
    override val proceedToPayment = "Proceder al Pago"
    
    override val date = "Fecha"
    override val time = "Hora"
    override val service = "Servicio"
    override val selectDateTime = "Seleccionar Fecha y Hora"
    override val selectDate = "Seleccionar Fecha"
    override val selectTime = "Seleccionar Hora"
    
    override val tipPercentage = "Porcentaje de Propina"
    override val tip = "Propina"
    override val serviceAmount = "Monto del Servicio"
    override val totalAmount = "Monto Total"
    override val payNow = "Pagar Ahora"
    override val payment = "Pago"
    override val paymentFailed = "El Pago Falló"
    override val paymentSuccess = "¡Pago Exitoso!"
    override val transactionId = "ID de Transacción"
    override val retryPayment = "Reintentar Pago"
    
    override val bookingConfirmed = "¡Reserva Confirmada!"
    override val bookingConfirmationMessage = "Su cita ha sido reservada exitosamente. Recibirá un correo de confirmación pronto."
    override val whatsNext = "¿Qué sigue?"
    override val checkEmail = "Verificar Correo - Se ha enviado una confirmación con todos los detalles"
    override val setReminder = "Establecer Recordatorio - Marque su calendario"
    override val arriveEarly = "Llegar Temprano - Por favor llegue 5-10 minutos antes"
    override val bookAnother = "Reservar Otra Cita"
    
    override val settings = "Configuración"
    override val language = "Idioma"
    override val changeLanguage = "Cambiar Idioma"
    override val selectLanguage = "Seleccionar Idioma"
    override val languageChanged = "Idioma cambiado exitosamente"
    override val preferences = "Preferencias"
    override val account = "Cuenta"
    override val profile = "Perfil"
    override val notifications = "Notificaciones"
    override val about = "Acerca de"
    override val logout = "Cerrar Sesión"
    
    override val networkError = "Error de red. Verifique su conexión."
    override val unexpectedError = "Ocurrió un error inesperado"
    override val fieldRequired = "Este campo es obligatorio"
    override val pleaseCompleteAllFields = "Complete todos los campos requeridos"
    override val barberNotSelected = "Por favor seleccione un barbero"
    override val serviceNotSelected = "Por favor seleccione un servicio"
    
    override val processingPayment = "Procesando Pago..."
    override val orderSummary = "Resumen del Pedido"
    override val transactionDetails = "Detalles de la Transacción"
    override val continueButton = "Continuar"
    override val paymentErrorMessage = "Ocurrió un error durante el pago. Intente de nuevo."
    override val noBarbersAvailable = "No hay barberos disponibles"
}

class FrenchStrings : LocalizedStrings {
    override val welcomeMessage = "Bienvenue chez NearBarbers"
    override val loading = "Chargement..."
    override val error = "Erreur"
    override val success = "Succès"
    override val retry = "Réessayer"
    override val cancel = "Annuler"
    override val ok = "OK"
    override val save = "Enregistrer"
    override val delete = "Supprimer"
    override val edit = "Modifier"
    
    override val loginTitle = "Bienvenue chez NearBarbers"
    override val email = "Email"
    override val password = "Mot de passe"
    override val loginButton = "Se connecter"
    override val loginError = "La connexion a échoué. Veuillez réessayer."
    override val emailEmpty = "L'email ne peut pas être vide"
    override val passwordEmpty = "Le mot de passe ne peut pas être vide"
    override val invalidEmail = "Veuillez entrer une adresse e-mail valide"
    override val createAccount = "Créer un compte"
    override val confirmPassword = "Confirmer le mot de passe"
    override val signUpButton = "S'inscrire"
    override val dontHaveAccount = "Pas de compte ? Inscrivez-vous"
    override val alreadyHaveAccount = "Déjà un compte ? Connexion"
    override val passwordsDontMatch = "Les mots de passe ne correspondent pas"
    override val passwordTooShort = "Le mot de passe doit contenir au moins 6 caractères"
    
    override val selectBarber = "Sélectionner un Barbier"
    override val barberName = "Nom du Barbier"
    override val specialty = "Spécialité"
    override val rating = "Note"
    override val availableSlots = "Créneaux disponibles"
    override val selectService = "Sélectionner un Service"
    override val bookAppointment = "Réserver une Rendez-vous"
    override val proceedToPayment = "Procéder au Paiement"
    
    override val date = "Date"
    override val time = "Heure"
    override val service = "Service"
    override val selectDateTime = "Sélectionner Date et Heure"
    override val selectDate = "Sélectionner Date"
    override val selectTime = "Sélectionner Heure"
    
    override val tipPercentage = "Pourcentage de Pourboire"
    override val tip = "Pourboire"
    override val serviceAmount = "Montant du Service"
    override val totalAmount = "Montant Total"
    override val payNow = "Payer Maintenant"
    override val payment = "Paiement"
    override val paymentFailed = "Le Paiement a Échoué"
    override val paymentSuccess = "Paiement Réussi!"
    override val transactionId = "ID de Transaction"
    override val retryPayment = "Réessayer le Paiement"
    
    override val bookingConfirmed = "Rendez-vous Confirmé!"
    override val bookingConfirmationMessage = "Votre rendez-vous a été réservé avec succès. Un email de confirmation vous sera envoyé prochainement."
    override val whatsNext = "Et Après?"
    override val checkEmail = "Vérifier Email - Une confirmation a été envoyée avec tous les détails"
    override val setReminder = "Définir Rappel - Marquez votre calendrier"
    override val arriveEarly = "Arriver Tôt - Veuillez arriver 5-10 minutes avant"
    override val bookAnother = "Réserver un Autre Rendez-vous"
    
    override val settings = "Paramètres"
    override val language = "Langue"
    override val changeLanguage = "Changer la Langue"
    override val selectLanguage = "Sélectionner la Langue"
    override val languageChanged = "Langue modifiée avec succès"
    override val preferences = "Préférences"
    override val account = "Compte"
    override val profile = "Profil"
    override val notifications = "Notifications"
    override val about = "À Propos"
    override val logout = "Se Déconnecter"
    
    override val networkError = "Erreur réseau. Veuillez vérifier votre connexion."
    override val unexpectedError = "Une erreur inattendue s'est produite"
    override val fieldRequired = "Ce champ est obligatoire"
    override val pleaseCompleteAllFields = "Veuillez remplir tous les champs requis"
    override val barberNotSelected = "Veuillez sélectionner un barbier"
    override val serviceNotSelected = "Veuillez sélectionner un service"
    
    override val processingPayment = "Traitement du Paiement..."
    override val orderSummary = "Résumé de la Commande"
    override val transactionDetails = "Détails de la Transaction"
    override val continueButton = "Continuer"
    override val paymentErrorMessage = "Une erreur s'est produite lors du paiement. Veuillez réessayer."
    override val noBarbersAvailable = "Aucun barbier disponible"
}

class GermanStrings : LocalizedStrings {
    override val welcomeMessage = "Willkommen bei NearBarbers"
    override val loading = "Wird geladen..."
    override val error = "Fehler"
    override val success = "Erfolg"
    override val retry = "Erneut versuchen"
    override val cancel = "Abbrechen"
    override val ok = "OK"
    override val save = "Speichern"
    override val delete = "Löschen"
    override val edit = "Bearbeiten"
    
    override val loginTitle = "Willkommen bei NearBarbers"
    override val email = "E-Mail"
    override val password = "Passwort"
    override val loginButton = "Anmelden"
    override val loginError = "Anmeldung fehlgeschlagen. Bitte versuchen Sie es erneut."
    override val emailEmpty = "E-Mail darf nicht leer sein"
    override val passwordEmpty = "Passwort darf nicht leer sein"
    override val invalidEmail = "Bitte geben Sie eine gültige E-Mail-Adresse ein"
    override val createAccount = "Konto erstellen"
    override val confirmPassword = "Passwort bestätigen"
    override val signUpButton = "Registrieren"
    override val dontHaveAccount = "Noch kein Konto? Jetzt registrieren"
    override val alreadyHaveAccount = "Bereits ein Konto? Anmelden"
    override val passwordsDontMatch = "Passwörter stimmen nicht überein"
    override val passwordTooShort = "Passwort muss mindestens 6 Zeichen haben"
    
    override val selectBarber = "Friseur auswählen"
    override val barberName = "Friseurname"
    override val specialty = "Spezialität"
    override val rating = "Bewertung"
    override val availableSlots = "Verfügbare Slots"
    override val selectService = "Service auswählen"
    override val bookAppointment = "Termin buchen"
    override val proceedToPayment = "Zur Zahlung fortfahren"
    
    override val date = "Datum"
    override val time = "Zeit"
    override val service = "Service"
    override val selectDateTime = "Datum und Uhrzeit auswählen"
    override val selectDate = "Datum auswählen"
    override val selectTime = "Zeit auswählen"
    
    override val tipPercentage = "Trinkgeldprozentsatz"
    override val tip = "Trinkgeld"
    override val serviceAmount = "Servicegebühr"
    override val totalAmount = "Gesamtbetrag"
    override val payNow = "Jetzt bezahlen"
    override val payment = "Zahlung"
    override val paymentFailed = "Zahlung fehlgeschlagen"
    override val paymentSuccess = "Zahlung erfolgreich!"
    override val transactionId = "Transaktions-ID"
    override val retryPayment = "Zahlung erneut versuchen"
    
    override val bookingConfirmed = "Buchung bestätigt!"
    override val bookingConfirmationMessage = "Ihr Termin wurde erfolgreich gebucht. Sie erhalten in Kürze eine Bestätigungs-E-Mail."
    override val whatsNext = "Was ist als nächstes?"
    override val checkEmail = "E-Mail überprüfen - Eine Bestätigung mit allen Details wurde gesendet"
    override val setReminder = "Erinnerung einstellen - Markieren Sie Ihren Kalender"
    override val arriveEarly = "Rechtzeitig ankunft - Bitte kommen Sie 5-10 Minuten früher"
    override val bookAnother = "Einen weiteren Termin buchen"
    
    override val settings = "Einstellungen"
    override val language = "Sprache"
    override val changeLanguage = "Sprache ändern"
    override val selectLanguage = "Sprache auswählen"
    override val languageChanged = "Sprache erfolgreich geändert"
    override val preferences = "Voreinstellungen"
    override val account = "Konto"
    override val profile = "Profil"
    override val notifications = "Benachrichtigungen"
    override val about = "Über"
    override val logout = "Abmelden"
    
    override val networkError = "Netzwerkfehler. Bitte überprüfen Sie Ihre Verbindung."
    override val unexpectedError = "Ein unerwarteter Fehler ist aufgetreten"
    override val fieldRequired = "Dieses Feld ist erforderlich"
    override val pleaseCompleteAllFields = "Bitte füllen Sie alle erforderlichen Felder aus"
    override val barberNotSelected = "Bitte wählen Sie einen Friseur"
    override val serviceNotSelected = "Bitte wählen Sie einen Service"
    
    override val processingPayment = "Zahlung wird verarbeitet..."
    override val orderSummary = "Bestellübersicht"
    override val transactionDetails = "Transaktionsdetails"
    override val continueButton = "Weiter"
    override val paymentErrorMessage = "Bei der Zahlung ist ein Fehler aufgetreten. Bitte versuchen Sie es erneut."
    override val noBarbersAvailable = "Keine Friseure verfügbar"
}

class PortugueseStrings : LocalizedStrings {
    override val welcomeMessage = "Bem-vindo ao NearBarbers"
    override val loading = "Carregando..."
    override val error = "Erro"
    override val success = "Sucesso"
    override val retry = "Tentar Novamente"
    override val cancel = "Cancelar"
    override val ok = "OK"
    override val save = "Salvar"
    override val delete = "Deletar"
    override val edit = "Editar"
    
    override val loginTitle = "Bem-vindo ao NearBarbers"
    override val email = "Email"
    override val password = "Senha"
    override val loginButton = "Fazer Login"
    override val loginError = "Falha no login. Tente novamente."
    override val emailEmpty = "Email não pode estar vazio"
    override val passwordEmpty = "Senha não pode estar vazia"
    override val invalidEmail = "Por favor, insira um email válido"
    override val createAccount = "Criar conta"
    override val confirmPassword = "Confirmar senha"
    override val signUpButton = "Cadastrar"
    override val dontHaveAccount = "Não tem conta? Cadastre-se"
    override val alreadyHaveAccount = "Já tem conta? Entrar"
    override val passwordsDontMatch = "As senhas não coincidem"
    override val passwordTooShort = "A senha deve ter pelo menos 6 caracteres"
    
    override val selectBarber = "Selecionar um Barbeiro"
    override val barberName = "Nome do Barbeiro"
    override val specialty = "Especialidade"
    override val rating = "Avaliação"
    override val availableSlots = "Horários disponíveis"
    override val selectService = "Selecionar Serviço"
    override val bookAppointment = "Agendar Consulta"
    override val proceedToPayment = "Prosseguir para Pagamento"
    
    override val date = "Data"
    override val time = "Hora"
    override val service = "Serviço"
    override val selectDateTime = "Selecionar Data e Hora"
    override val selectDate = "Selecionar Data"
    override val selectTime = "Selecionar Hora"
    
    override val tipPercentage = "Percentual de Gorjeta"
    override val tip = "Gorjeta"
    override val serviceAmount = "Valor do Serviço"
    override val totalAmount = "Valor Total"
    override val payNow = "Pagar Agora"
    override val payment = "Pagamento"
    override val paymentFailed = "Pagamento Falhou"
    override val paymentSuccess = "Pagamento Bem-sucedido!"
    override val transactionId = "ID da Transação"
    override val retryPayment = "Tentar Pagamento Novamente"
    
    override val bookingConfirmed = "Reserva Confirmada!"
    override val bookingConfirmationMessage = "Sua consulta foi agendada com sucesso. Você receberá um email de confirmação em breve."
    override val whatsNext = "Próximas Ações"
    override val checkEmail = "Verificar Email - Uma confirmação foi enviada com todos os detalhes"
    override val setReminder = "Definir Alerta - Marque seu calendário"
    override val arriveEarly = "Chegar Cedo - Por favor, chegue 5-10 minutos antes"
    override val bookAnother = "Agendar Outra Consulta"
    
    override val settings = "Configurações"
    override val language = "Idioma"
    override val changeLanguage = "Mudar Idioma"
    override val selectLanguage = "Selecionar Idioma"
    override val languageChanged = "Idioma alterado com sucesso"
    override val preferences = "Preferências"
    override val account = "Conta"
    override val profile = "Perfil"
    override val notifications = "Notificações"
    override val about = "Sobre"
    override val logout = "Fazer Logout"
    
    override val networkError = "Erro de rede. Verifique sua conexão."
    override val unexpectedError = "Um erro inesperado ocorreu"
    override val fieldRequired = "Este campo é obrigatório"
    override val pleaseCompleteAllFields = "Por favor, complete todos os campos obrigatórios"
    override val barberNotSelected = "Por favor, selecione um barbeiro"
    override val serviceNotSelected = "Por favor, selecione um serviço"
    
    override val processingPayment = "Processando Pagamento..."
    override val orderSummary = "Resumo do Pedido"
    override val transactionDetails = "Detalhes da Transação"
    override val continueButton = "Continuar"
    override val paymentErrorMessage = "Ocorreu um erro durante o pagamento. Por favor, tente novamente."
    override val noBarbersAvailable = "Nenhum barbeiro disponível"
}

class HindiStrings : LocalizedStrings {
    override val welcomeMessage = "NearBarbers में आपका स्वागत है"
    override val loading = "लोड हो रहा है..."
    override val error = "त्रुटि"
    override val success = "सफलता"
    override val retry = "फिर से कोशिश करें"
    override val cancel = "रद्द करें"
    override val ok = "ठीक है"
    override val save = "बचाएं"
    override val delete = "हटाएं"
    override val edit = "संपादित करें"
    
    override val loginTitle = "NearBarbers में आपका स्वागत है"
    override val email = "ईमेल"
    override val password = "पासवर्ड"
    override val loginButton = "लॉगिन करें"
    override val loginError = "लॉगिन विफल। कृपया फिर से प्रयास करें।"
    override val emailEmpty = "ईमेल खाली नहीं हो सकता"
    override val passwordEmpty = "पासवर्ड खाली नहीं हो सकता"
    override val invalidEmail = "कृपया एक वैध ईमेल दर्ज करें"
    override val createAccount = "खाता बनाएं"
    override val confirmPassword = "पासवर्ड की पुष्टि करें"
    override val signUpButton = "साइन अप करें"
    override val dontHaveAccount = "खाता नहीं है? साइन अप करें"
    override val alreadyHaveAccount = "पहले से खाता है? लॉगिन करें"
    override val passwordsDontMatch = "पासवर्ड मेल नहीं खाते"
    override val passwordTooShort = "पासवर्ड कम से कम 6 अक्षर का होना चाहिए"
    
    override val selectBarber = "एक नाई चुनें"
    override val barberName = "नाई का नाम"
    override val specialty = "विशेषता"
    override val rating = "रेटिंग"
    override val availableSlots = "उपलब्ध स्लॉट"
    override val selectService = "सेवा चुनें"
    override val bookAppointment = "नियुक्ति बुक करें"
    override val proceedToPayment = "भुगतान के लिए आगे बढ़ें"
    
    override val date = "तारीख"
    override val time = "समय"
    override val service = "सेवा"
    override val selectDateTime = "तारीख और समय चुनें"
    override val selectDate = "तारीख चुनें"
    override val selectTime = "समय चुनें"
    
    override val tipPercentage = "टिप प्रतिशत"
    override val tip = "टिप"
    override val serviceAmount = "सेवा राशि"
    override val totalAmount = "कुल राशि"
    override val payNow = "अभी भुगतान करें"
    override val payment = "भुगतान"
    override val paymentFailed = "भुगतान विफल"
    override val paymentSuccess = "भुगतान सफल!"
    override val transactionId = "लेनदेन आईडी"
    override val retryPayment = "भुगतान फिर से करने का प्रयास करें"
    
    override val bookingConfirmed = "बुकिंग की पुष्टि हुई!"
    override val bookingConfirmationMessage = "आपकी नियुक्ति सफलतापूर्वक बुक हो गई है। आपको शीघ्र ही एक पुष्टि ईमेल प्राप्त होगा।"
    override val whatsNext = "आगे क्या?"
    override val checkEmail = "ईमेल की जांच करें - सभी विवरण के साथ एक पुष्टि भेजी गई है"
    override val setReminder = "रिमाइंडर सेट करें - अपने कैलेंडर में चिह्नित करें"
    override val arriveEarly = "जल्दी पहुंचें - कृपया अपनी नियुक्ति से 5-10 मिनट पहले पहुंचें"
    override val bookAnother = "एक और नियुक्ति बुक करें"
    
    override val settings = "सेटिंग्स"
    override val language = "भाषा"
    override val changeLanguage = "भाषा बदलें"
    override val selectLanguage = "भाषा चुनें"
    override val languageChanged = "भाषा सफलतापूर्वक बदल गई"
    override val preferences = "प्राथमिकताएँ"
    override val account = "खाता"
    override val profile = "प्रोफाइल"
    override val notifications = "सूचनाएँ"
    override val about = "के बारे में"
    override val logout = "लॉग आउट"
    
    override val networkError = "नेटवर्क त्रुटि। अपना कनेक्शन जांचें।"
    override val unexpectedError = "एक अप्रत्याशित त्रुटि हुई"
    override val fieldRequired = "यह क्षेत्र आवश्यक है"
    override val pleaseCompleteAllFields = "कृपया सभी आवश्यक फ़ील्ड पूरी करें"
    override val barberNotSelected = "कृपया एक नाई चुनें"
    override val serviceNotSelected = "कृपया एक सेवा चुनें"
    
    override val processingPayment = "भुगतान प्रोसेस हो रहा है..."
    override val orderSummary = "ऑर्डर सारांश"
    override val transactionDetails = "लेनदेन विवरण"
    override val continueButton = "जारी रखें"
    override val paymentErrorMessage = "भुगतान के दौरान एक त्रुटि हुई। कृपया पुनः प्रयास करें।"
    override val noBarbersAvailable = "कोई नाई उपलब्ध नहीं है"
}
