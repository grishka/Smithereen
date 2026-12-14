package smithereen.activitypub.objects.activities;

import smithereen.activitypub.objects.Activity;
import smithereen.activitypub.objects.AllowsInlinedObjects;

@AllowsInlinedObjects
public class Create extends Activity{
	@Override
	public String getType(){
		return "Create";
	}
}
