package MiniGames;

import org.omg.PortableServer.Servant;
import org.omg.CORBA.portable.*;

/**
 * POA (Portable Object Adapter) class pour PlayerManager CORBA
 * Placez ce fichier dans: src/main/java/MiniGames/PlayerManagerPOA.java
 */
public abstract class PlayerManagerPOA extends Servant implements PlayerManager, InvokeHandler {

    private static java.util.Hashtable _methods = new java.util.Hashtable();

    static {
        _methods.put("registerPlayer", 0);
        _methods.put("getOnlinePlayers", 1);
        _methods.put("requestGame", 2);
        _methods.put("getGameServerInfo", 3);
    }

    @Override
    public OutputStream _invoke(String $method, InputStream in, ResponseHandler $rh) {
        OutputStream out = null;
        Integer __method = (Integer) _methods.get($method);

        if (__method == null) {
            throw new org.omg.CORBA.BAD_OPERATION(0, org.omg.CORBA.CompletionStatus.COMPLETED_MAYBE);
        }

        switch (__method) {
            case 0: { // registerPlayer
                String name = in.read_string();
                boolean $result = this.registerPlayer(name);
                out = $rh.createReply();
                out.write_boolean($result);
                break;
            }

            case 1: { // getOnlinePlayers
                String $result = this.getOnlinePlayers();
                out = $rh.createReply();
                out.write_string($result);
                break;
            }

            case 2: { // requestGame
                String requester = in.read_string();
                String opponentName = in.read_string();
                String gameType = in.read_string();
                String $result = this.requestGame(requester, opponentName, gameType);
                out = $rh.createReply();
                out.write_string($result);
                break;
            }

            case 3: { // getGameServerInfo
                String gameType = in.read_string();
                String $result = this.getGameServerInfo(gameType);
                out = $rh.createReply();
                out.write_string($result);
                break;
            }

            default:
                throw new org.omg.CORBA.BAD_OPERATION(0, org.omg.CORBA.CompletionStatus.COMPLETED_MAYBE);
        }

        return out;
    }

    private static String[] __ids = {
            "IDL:MiniGames/PlayerManager:1.0"
    };

    @Override
    public String[] _all_interfaces(org.omg.PortableServer.POA poa, byte[] objectId) {
        return __ids.clone();
    }

    public PlayerManager _this() {
        return PlayerManagerHelper.narrow(super._this_object());
    }

    public PlayerManager _this(org.omg.CORBA.ORB orb) {
        return PlayerManagerHelper.narrow(super._this_object(orb));
    }
}