import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'
import keycloak from "./auth/keycloak.ts";
import {BrowserRouter} from "react-router";
import type {User} from "./models/User.ts";
import {createUser, getCurrentUser} from "./api/userApi.ts";
import {checkBackendConnection} from "./api/apiClient.ts";

async function initUser(): Promise<User> {
    try {
        return await getCurrentUser();
    } catch (error){
        if (error instanceof Response && error.status === 404) {
            return await createUser();
        }

        throw error;
    }
}

async function startApplication(): Promise<void> {
    const root = createRoot(document.getElementById("root")!);

    try {
        const authenticated = await keycloak.init({
            onLoad: "login-required",
            pkceMethod: "S256",
            checkLoginIframe: false
        });

        if (!authenticated) {
            return;
        }

        await checkBackendConnection();
        await initUser();

    } catch (error) {
        window.history.replaceState(null, "", "/error");
    }

    root.render(
        <StrictMode>
            <BrowserRouter>
                <App />
            </BrowserRouter>
        </StrictMode>
    );
}

void startApplication();
