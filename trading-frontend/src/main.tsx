import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'
import keycloak from "./auth/keycloak.ts";
import {BrowserRouter} from "react-router";
import type {User} from "./models/User.ts";
import {createUser, getCurrentUser} from "./api/userApi.ts";
import {checkBackendConnection} from "./api/apiClient.ts";
import {postIbkrUser} from "./api/IbkrApi.ts";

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

async function createIbkrUser(): Promise<boolean> {
    try {
        return await postIbkrUser(import.meta.env.VITE_IBKR_ACCOUNT_ID);
    } catch (error) {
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
        try {
            await createIbkrUser();
        }catch(error) {
            console.error(error);
        }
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
