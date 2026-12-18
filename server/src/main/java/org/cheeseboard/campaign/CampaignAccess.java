package org.cheeseboard.campaign;

import org.cheeseboard.account.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * The one place that answers "may this user touch this campaign?".
 * Outsiders get "404 Not Found", so they can't even tell the campaign exists.
 */
@Component
public class CampaignAccess {

    private final MembershipRepository memberships;

    public CampaignAccess(MembershipRepository memberships) {
        this.memberships = memberships;
    }

    public Role roleIn(Long campaignId, User user) {
        return memberships.findByCampaignIdAndUserId(campaignId, user.getId())
                .map(Membership::getRole)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public void requireGm(Long campaignId, User user) {
        if (roleIn(campaignId, user) != Role.GM) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "only the GM can do that");
        }
    }
}
