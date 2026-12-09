import {StrictMode} from 'react'
import {createRoot} from 'react-dom/client'
import App from './App.tsx'
import '@fontsource-variable/inter'
import './index.css'

const umamiSrc = import.meta.env.VITE_UMAMI_SRC;
const umamiWebsiteId = import.meta.env.VITE_UMAMI_WEBSITE_ID;
if (umamiSrc && umamiWebsiteId) {
    const script = document.createElement('script');
    script.defer = true;
    script.src = umamiSrc;
    script.dataset.websiteId = umamiWebsiteId;
    document.head.appendChild(script);
}

createRoot(document.getElementById('root')!).render(
    <StrictMode>
        <App/>
    </StrictMode>,
)
