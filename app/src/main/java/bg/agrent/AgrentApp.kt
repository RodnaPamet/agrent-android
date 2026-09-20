package bg.agrent

import android.app.Application
import bg.agrent.api.ApiClient
import bg.agrent.auth.AuthClient
import bg.agrent.auth.TokenStore

/** Hand-rolled DI: three objects, one lifetime. A framework would be more
 *  machinery than the slice has moving parts. */
class AgrentApp : Application() {
    lateinit var tokens: TokenStore; private set
    lateinit var auth: AuthClient; private set
    lateinit var api: ApiClient; private set

    override fun onCreate() {
        super.onCreate()
        tokens = TokenStore(this)
        auth = AuthClient(tokens)
        api = ApiClient(tokens)
    }
}
