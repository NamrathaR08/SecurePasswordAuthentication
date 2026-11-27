package gui;

import security.PasswordHasher;
import security.SaltGenerator;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.HexFormat;

public class SecurityAnalysisFrame extends JDialog {
    public SecurityAnalysisFrame(MainFrame owner){
        super(owner,"Hashing and salting demonstration",true);setSize(650,390);setLocationRelativeTo(owner);
        setLayout(new BorderLayout(8,8));
        JPanel top=new JPanel(new BorderLayout(6,6));top.setBorder(BorderFactory.createEmptyBorder(12,12,4,12));
        top.add(new JLabel("Demo password (use a sample, not a real password):"),BorderLayout.NORTH);
        JPasswordField input=new JPasswordField();top.add(input,BorderLayout.CENTER);add(top,BorderLayout.NORTH);
        JTextArea output=new JTextArea();output.setEditable(false);output.setLineWrap(true);output.setWrapStyleWord(true);
        output.setFont(new Font(Font.MONOSPACED,Font.PLAIN,12));add(new JScrollPane(output),BorderLayout.CENTER);
        JButton run=new JButton("Generate comparison");
        run.addActionListener(e->{char[] password=input.getPassword();byte[] saltA=SaltGenerator.generateSalt(),saltB=SaltGenerator.generateSalt();
            try{
                byte[] hashA=PasswordHasher.hash(password,saltA,PasswordHasher.DEFAULT_ITERATIONS);
                byte[] hashB=PasswordHasher.hash(password,saltB,PasswordHasher.DEFAULT_ITERATIONS);
                output.setText("Same sample password used for both PBKDF2 runs.\n\n"+
                    "Salt A: "+HexFormat.of().formatHex(saltA)+"\nPBKDF2 hash A: "+HexFormat.of().formatHex(hashA)+
                    "\n\nSalt B: "+HexFormat.of().formatHex(saltB)+"\nPBKDF2 hash B: "+HexFormat.of().formatHex(hashB)+
                    "\n\nThe PBKDF2 outputs differ because each run uses a different random salt.\n"+
                    "Both runs use secure PBKDF2-HMAC-SHA-256 password hashing.");
                Arrays.fill(hashA,(byte)0);Arrays.fill(hashB,(byte)0);
            }catch(Exception ex){output.setText("Demo failed: "+ex.getMessage());}
            finally{Arrays.fill(password,'\0');Arrays.fill(saltA,(byte)0);Arrays.fill(saltB,(byte)0);input.setText("");}});
        JPanel bottom=new JPanel();bottom.add(run);add(bottom,BorderLayout.SOUTH);
    }
}
