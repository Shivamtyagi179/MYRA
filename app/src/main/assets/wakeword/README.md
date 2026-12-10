# Client-provisioned “Hey MYRA” wake model

Place the Picovoice Console-generated English custom keyword file here as:

`hey_myra.ppn`

Do not commit the model or an AccessKey to source control. The client enters the
AccessKey at runtime in MYRA Trust Center; it is encrypted with Android Keystore
and is not included in the APK. The app refuses to claim ambient wake capability
until both assets are present.
