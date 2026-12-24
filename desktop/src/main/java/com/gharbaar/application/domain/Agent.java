package com.gharbaar.application.domain;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  Agent  extends User          (DCD class)
 *
 * [OOP: Inheritance]   Agent IS-A User (table agents -> users).
 * [GRASP: Creator]     Agent "lists" PropertyListing, so the Agent creates
 *                      it: createListing()  (SD UC-03 step 9-10).
 * [GRASP: Information Expert] Agent knows which listings are his:
 *                      ownsListing()  (SD UC-04 step 8).
 * [UML: Aggregation]   Agent 1 --- 0..* PropertyListing. Listings point to
 *                      their owner, but an Agent object does not own the
 *                      lifetime of PropertyListing objects in memory.
 * =====================================================================
 */
public class Agent extends User {

    public Agent(int userID, String username, String passwordHash, String name, String phone) {
        super(userID, username, passwordHash, name, phone);
    }

    // [GRASP: Creator]  + createListing(d, photoPath): PropertyListing
    public PropertyListing createListing(ListingDetails d, String photoPath) {
        return new PropertyListing(this, d, photoPath);
    }

    // [GRASP: Information Expert]  + ownsListing(l): boolean
    public boolean ownsListing(PropertyListing l) {
        return l != null && l.getOwner() != null && l.getOwner().getUserID() == this.userID;
    }

    @Override public String getRole() { return "AGENT"; }
    @Override public String getHomeView() { return "MyListingsView"; }
}
