package smithereen.model;

import java.net.URI;
import java.time.Instant;

public class ActorStatus{
	public String text;
	public Instant updatedAt;
	public Instant expiry;
	public URI apId;
	public transient int ownerID;

	public ActorStatus(){}

	public ActorStatus(String text, Instant updatedAt, Instant expiry, URI apId){
		this.text=text;
		this.updatedAt=updatedAt;
		this.expiry=expiry;
		this.apId=apId;
	}

	public ActorStatus(String text, Instant updatedAt, Instant expiry, URI apId, int ownerID){
		this.text=text;
		this.updatedAt=updatedAt;
		this.expiry=expiry;
		this.apId=apId;
		this.ownerID=ownerID;
	}

	public boolean isExpired(){
		return expiry!=null && expiry.isBefore(Instant.now());
	}

	public ActorStatus withText(String text){
		return new ActorStatus(text, updatedAt, expiry, apId);
	}
}
