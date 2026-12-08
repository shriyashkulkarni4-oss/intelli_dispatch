import { initializeApp } from 'firebase/app';
import { browserSessionPersistence, getAuth, setPersistence } from 'firebase/auth';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY || 'AIzaSyAg-QmgPkrobRrGNrmtVAqI0P68Gy-xOrc',
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || 'intellidispatch-ba51a.firebaseapp.com',
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || 'intellidispatch-ba51a',
  storageBucket:
    import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || 'intellidispatch-ba51a.firebasestorage.app',
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || '144076282806',
  appId:
    import.meta.env.VITE_FIREBASE_APP_ID || '1:144076282806:web:95f8f1d4b3a40880be7f17',
  measurementId: import.meta.env.VITE_FIREBASE_MEASUREMENT_ID || 'G-4YZ86CDYM9',
  databaseURL:
    import.meta.env.VITE_FIREBASE_DATABASE_URL ||
    'https://intellidispatch-ba51a-default-rtdb.asia-southeast1.firebasedatabase.app',
};

export const firebaseApp = initializeApp(firebaseConfig);
export const firebaseAuth = getAuth(firebaseApp);

// Keep auth per browser tab so multiple users can stay signed in side-by-side in separate tabs.
export const authPersistenceReady = setPersistence(
  firebaseAuth,
  browserSessionPersistence
).catch(() => {});
