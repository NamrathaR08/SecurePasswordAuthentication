import database.DatabaseConnection;
import gui.MainFrame;
import javax.swing.*;

public class Main {
    public static void main(String[] args){
        try{DatabaseConnection.initializeDatabase();}
        catch(Exception e){JOptionPane.showMessageDialog(null,"Database initialization failed: "+e.getMessage(),"Startup error",JOptionPane.ERROR_MESSAGE);return;}
        SwingUtilities.invokeLater(()->{
            try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}
            catch(Exception ignored){}
            new MainFrame().setVisible(true);
        });
    }
}
