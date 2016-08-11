import subprocess
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios ../../../config3.txt 22500 26100 86400', shell=True)

subprocess.call('java -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios ../../../config3.txt 22500 26100 86400', shell=True)

subprocess.call('java -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios ../../../config3.txt 26100 56100 86400', shell=True)
