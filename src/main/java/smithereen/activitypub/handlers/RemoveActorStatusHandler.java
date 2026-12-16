package smithereen.activitypub.handlers;

import java.sql.SQLException;

import smithereen.activitypub.ActivityHandlerContext;
import smithereen.activitypub.ActivityTypeHandler;
import smithereen.activitypub.objects.ActivityPubActorStatus;
import smithereen.activitypub.objects.Actor;
import smithereen.activitypub.objects.activities.Remove;
import smithereen.exceptions.UserActionNotAllowedException;
import smithereen.model.ActorStatus;
import smithereen.model.ForeignGroup;
import smithereen.model.ForeignUser;

public class RemoveActorStatusHandler extends ActivityTypeHandler<Actor, Remove, ActivityPubActorStatus>{
	@Override
	public void handle(ActivityHandlerContext context, Actor actor, Remove activity, ActivityPubActorStatus object) throws SQLException{
		if(!object.attributedTo.equals(actor.activityPubID))
			throw new UserActionNotAllowedException("This status does not belong to this actor");
		if(actor instanceof ForeignUser user)
			context.appContext.getUsersController().updateStatus(user, (ActorStatus)null);
		else if(actor instanceof ForeignGroup group)
			context.appContext.getGroupsController().updateStatus(group, (ActorStatus)null);
	}
}
