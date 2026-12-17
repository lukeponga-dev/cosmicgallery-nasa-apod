# Privacy Policy for Cosmic Explorer

**Effective Date:** December 17, 2026  
**Last Updated:** December 17, 2026  
**Developer / Publisher:** Development Designs Ltd  
**Contact Email:** [developmentdesignsltd@gmail.com](mailto:developmentdesignsltd@gmail.com)  
**Application ID:** `com.aistudio.cosmosexplorer.space`  

---

## 1. Overview
This Privacy Policy describes how **Development Designs Ltd** ("we", "our", or "us") collects, uses, and safeguards information when you use the **Cosmic Explorer (NASA APOD)** mobile application ("App") on Android devices.

Cosmic Explorer is an educational astronomy application designed to let users explore NASA's Astronomy Picture of the Day (APOD), browse celestial imagery, ask educational astronomy questions via an AI Guide, and bookmark celestial favorites.

---

## 2. Information Collection and Use
We believe in privacy by design. Our application is built to minimize data collection:

- **No Account Registration:** You do not need to register, create an account, or provide personal information (such as your name, email, or telephone number) to use Cosmic Explorer.
- **No Location Data:** Cosmic Explorer does not track, request, or collect your GPS, network, or physical location.
- **No Advertising or Behavioral Tracking:** We do not include third-party advertising SDKs or tracking networks. We do not sell or monetize personal user data.
- **Local-Only Bookmarks:** Any astronomy pictures or videos saved to "Favorites" are stored strictly on your local device in a private SQLite (Room) database. No bookmarks or user interactions are sent to our servers.

---

## 3. Device Permissions
Cosmic Explorer requests only the minimal permissions required to function:

| Permission | Technical Name | Purpose |
| :--- | :--- | :--- |
| **Internet Access** | `android.permission.INTERNET` | Required to retrieve daily astronomy images, videos, and scientific descriptions from NASA's public servers, and to communicate with Firebase AI for the AI Cosmos Guide. |
| **Network State** | `android.permission.ACCESS_NETWORK_STATE` | Used to detect whether an active internet connection is present so the App can seamlessly serve cached offline content. |

---

## 4. Third-Party Services
To provide educational astronomy content, Cosmic Explorer interacts with the following services:

1. **NASA Open APIs (`science.nasa.gov` & `api.nasa.gov`):**
   - The App requests publicly accessible astronomical media and captions provided by NASA.
   - Communications are standard HTTPS requests and do not transmit personal user data.
2. **Google Firebase & Gemini AI (Firebase AI Logic):**
   - Used for the interactive **AI Cosmos Guide**.
   - Questions typed by users are transmitted securely via HTTPS to Google Gemini models to generate astronomical explanations. Prompts are not linked to any personal user profile or account.

---

## 5. Data Retention, Control, and Deletion
Because all user data (such as bookmarks and cached imagery) is stored locally on your device:
- **Individual Deletion:** You can delete any saved favorite at any time in the **Favorites** tab using the delete button.
- **Full Deletion:** You can delete all local data, cache, and preferences at any time by going to your Android device settings:  
  `Settings > Apps > Cosmic Explorer > Storage > Clear Storage`.
- **App Uninstall:** Uninstalling the application automatically deletes all locally stored databases and cache files.

---

## 6. Children's Privacy
Cosmic Explorer is a family-friendly educational application suitable for all ages. We do not knowingly collect personal identifiable information from children under 13 years of age. If you believe any personal data was inadvertently submitted, please contact us immediately for resolution.

---

## 7. Security
All communications between Cosmic Explorer and external APIs (NASA and Google Firebase) use modern industry-standard Transport Layer Security (HTTPS/TLS) encryption.

---

## 8. Changes to This Privacy Policy
We may update this policy periodically to reflect updates to the App or changes in applicable legal regulations. Any revisions will be published on this page with an updated "Last Updated" date.

---

## 9. Contact Us
If you have any questions or concerns regarding this Privacy Policy or the data practices of Cosmic Explorer, please contact us at:

**Development Designs Ltd**  
Email: [developmentdesignsltd@gmail.com](mailto:developmentdesignsltd@gmail.com)  
Application: Cosmic Explorer (NASA APOD)  
Package: `com.aistudio.cosmosexplorer.space`  
