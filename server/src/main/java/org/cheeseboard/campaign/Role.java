package org.cheeseboard.campaign;

/** What someone may do in a campaign. */
public enum Role {
    GM,        // runs the game: invites people, sees and edits everything
    PLAYER,    // chats, rolls, moves their own tokens
    SPECTATOR  // watches only
}
