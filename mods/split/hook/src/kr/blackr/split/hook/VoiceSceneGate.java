package kr.blackr.split.hook;







final class VoiceSceneGate {
    private boolean stock;
    static boolean listening(String scene){return "Scene_MAINMENU".equals(scene)||"Scene_PARTIAL_RESULT".equals(scene);}
    /** A screen fragment started. True when this one hands the session to stock. */
    boolean scene(String scene){return scene(scene,false);}
    /** answersCustom: the answer card (weather, …) is shown by this mod, so its scene keeps the custom look too. */
    boolean scene(String scene,boolean answersCustom){
        if(scene==null || !scene.startsWith("Scene_") || listening(scene) || stock)return false;
        if(notice(scene)){notice=true;return false;}
        if(answersCustom && answer(scene)){answer=true;return false;}
        stock=true;return true;
    }





    static boolean answer(String scene){return "Scene_NO_RECOG_SERVER_VIEW_TEMPLATE".equals(scene);}
    private boolean answer;
    boolean answer(){return answer && !stock;}
    boolean stock(){return stock;}




    static boolean notice(String scene){return "Scene_NO_RECOG_EXIT".equals(scene);}
    private boolean notice;
    boolean notice(){return notice && !stock;}
    /** The sentence never arrived: the stock screen shows it after all. */
    void giveToStock(){stock=true;}
}
