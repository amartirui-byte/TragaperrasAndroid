package com.example.tragaperras.ui;

import com.example.tragaperras.R;
import com.example.tragaperras.domain.CommunityException;

/** Asocia cada fallo de comunidad a un mensaje traducido y comprensible. */
final class CommunityErrors {
    /** La traducción se resuelve en la pantalla, sin conservar una referencia a la actividad. */
    private CommunityErrors() { }
    /** Mantiene los detalles de Firebase fuera de los mensajes visibles. */
    static int message(CommunityException error) {
        switch (error.reason) {
            case CONFIGURATION: return R.string.community_unconfigured;
            case SIGN_IN: return R.string.community_error_sign_in;
            case NO_ACCOUNT: return R.string.community_error_no_account;
            case CANCELLED: return R.string.community_error_cancelled;
            case NETWORK: return R.string.community_error_network;
            case PERMISSION: return R.string.community_error_permission;
            case PROFILE: return R.string.community_profile_needed;
            case ALIAS: return R.string.community_error_alias;
            case COINS: return R.string.no_coins;
            case LIMIT: return R.string.community_error_limit;
            case PENDING: return R.string.community_error_pending;
            default: return R.string.community_error_data;
        }
    }
}
